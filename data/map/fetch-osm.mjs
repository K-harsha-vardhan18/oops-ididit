// Downloads roads, hospitals and place names around Rairakhol, Odisha, from OpenStreetMap
// and turns them into the small JSON files the app uses.
//
//   node data/map/fetch-osm.mjs                 download, then write the files
//   node data/map/fetch-osm.mjs --save raw.json also keep the raw download
//   node data/map/fetch-osm.mjs --raw raw.json  use a saved download, no network
//
// Needs Node 18 or newer and nothing else. Data: OpenStreetMap contributors, ODbL.
// ambulance-bases.json is made up and written by hand; this script never touches it.

import { readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const BOX = { south: 20.9, west: 84.1, north: 21.25, east: 84.75 };
const SERVER = 'https://overpass-api.de/api/interpreter';
const SIMPLIFY_METRES = 10;
const OUT = dirname(fileURLToPath(import.meta.url));

// Places tagged as hospitals that clearly are not general hospitals. The reasons are in README.md.
const EXCLUDED_HOSPITALS = new Set([7713411963]); // "Kiddo Home"
// The name in the data is only "Government Hospital"; the village is in its addr:full tag.
const HOSPITAL_NAMES = new Map([[7713411920, 'Government Hospital, Pipalabahal']]);

// ---------------------------------------------------------------- download

async function download() {
  const box = `${BOX.south},${BOX.west},${BOX.north},${BOX.east}`;
  const query = `[out:json][timeout:120];
way["highway"~"^(trunk|primary|secondary|tertiary|unclassified|residential)(_link)?$"](${box});
out body geom;
nwr["amenity"="hospital"](${box});
out tags center;
node["place"~"^(city|town|village|hamlet|suburb)$"](${box});
out body;`;
  for (const waitSeconds of [30, 60, 120, 240, 0]) {
    const response = await fetch(SERVER, {
      method: 'POST',
      headers: {
        'User-Agent': 'road-network-poc/0.1',
        'Content-Type': 'application/x-www-form-urlencoded',
      },
      body: 'data=' + encodeURIComponent(query),
    });
    if (response.ok) return response.text();
    console.log(`Server answered ${response.status}. ${waitSeconds ? `Trying again in ${waitSeconds} s.` : ''}`);
    if (waitSeconds) await new Promise((done) => setTimeout(done, waitSeconds * 1000));
  }
  throw new Error('Download failed. No files were changed.');
}

const args = process.argv.slice(2);
const option = (name) => (args.includes(name) ? args[args.indexOf(name) + 1] : null);
const text = option('--raw') ? readFileSync(option('--raw'), 'utf8') : await download();
if (option('--save')) writeFileSync(option('--save'), text);
const raw = JSON.parse(text);
if (raw.remark) throw new Error('The server returned incomplete data: ' + raw.remark);

// ---------------------------------------------------------------- geometry

const inBox = (p) => p.lat >= BOX.south && p.lat <= BOX.north && p.lon >= BOX.west && p.lon <= BOX.east;

/** Great-circle distance in kilometres, with the same earth radius as HaversineUtil.java. */
function km(a, b) {
  const rad = Math.PI / 180;
  const h =
    Math.sin(((b.lat - a.lat) * rad) / 2) ** 2 +
    Math.cos(a.lat * rad) * Math.cos(b.lat * rad) * Math.sin(((b.lon - a.lon) * rad) / 2) ** 2;
  return 2 * 6371 * Math.asin(Math.sqrt(h));
}

/** Douglas-Peucker: drops points that are within SIMPLIFY_METRES of the simplified line. */
function simplify(points) {
  if (points.length < 3) return points;
  const first = points[0];
  const last = points[points.length - 1];
  const metresPerLon = 111195 * Math.cos((first.lat * Math.PI) / 180);
  const xy = (p) => [(p.lon - first.lon) * metresPerLon, (p.lat - first.lat) * 111195];
  const [ex, ey] = xy(last);
  const lengthSquared = ex * ex + ey * ey;
  let farthest = 0;
  let farthestIndex = 0;
  for (let i = 1; i < points.length - 1; i++) {
    const [x, y] = xy(points[i]);
    const t = lengthSquared ? Math.max(0, Math.min(1, (x * ex + y * ey) / lengthSquared)) : 0;
    const distance = Math.hypot(x - t * ex, y - t * ey);
    if (distance > farthest) [farthest, farthestIndex] = [distance, i];
  }
  if (farthest <= SIMPLIFY_METRES) return [first, last];
  return [...simplify(points.slice(0, farthestIndex + 1)).slice(0, -1), ...simplify(points.slice(farthestIndex))];
}

// ---------------------------------------------------------------- small pieces of road, inside the box only

const position = new Map(); // node id -> {lat, lon}
const pieces = []; // {from, to, km, road}; one-way pieces run from -> to
for (const way of raw.elements.filter((e) => e.type === 'way')) {
  const { highway, ref, oneway, junction } = way.tags;
  const backwards = oneway === '-1';
  const isOneWay = backwards || ['yes', '1', 'true'].includes(oneway) || (junction === 'roundabout' && oneway !== 'no');
  const road = { roadClass: highway, ref: ref ?? null, oneWay: isOneWay };
  for (let i = 1; i < way.nodes.length; i++) {
    let [a, b] = [i - 1, i];
    if (!inBox(way.geometry[a]) || !inBox(way.geometry[b]) || way.nodes[a] === way.nodes[b]) continue;
    if (backwards) [a, b] = [b, a];
    position.set(way.nodes[a], way.geometry[a]);
    position.set(way.nodes[b], way.geometry[b]);
    pieces.push({ from: way.nodes[a], to: way.nodes[b], km: km(way.geometry[a], way.geometry[b]), road });
  }
}
const totalKm = (list) => list.reduce((sum, piece) => sum + piece.km, 0);

// ---------------------------------------------------------------- keep the largest connected part

/** Largest set of nodes in which every node can reach every other one. */
function largestConnected(list, honourOneWay) {
  const forward = new Map();
  const backward = new Map();
  const add = (map, a, b) => (map.has(a) ? map.get(a).push(b) : map.set(a, [b]));
  for (const { from, to, road } of list) {
    add(forward, from, to);
    add(backward, to, from);
    if (!road.oneWay || !honourOneWay) {
      add(forward, to, from);
      add(backward, from, to);
    }
  }
  const reach = (start, map) => {
    const seen = new Set([start]);
    const queue = [start];
    while (queue.length) {
      for (const next of map.get(queue.pop()) ?? []) {
        if (!seen.has(next)) {
          seen.add(next);
          queue.push(next);
        }
      }
    }
    return seen;
  };
  const done = new Set();
  let best = new Set();
  let parts = 0;
  for (const start of new Set(list.flatMap((piece) => [piece.from, piece.to]))) {
    if (done.has(start)) continue;
    const back = reach(start, backward);
    const part = new Set([...reach(start, forward)].filter((node) => back.has(node)));
    part.forEach((node) => done.add(node));
    parts++;
    if (part.size > best.size) best = part;
  }
  return { nodes: best, parts };
}
const within = (nodes) => (piece) => nodes.has(piece.from) && nodes.has(piece.to);

const joined = largestConnected(pieces, false);
const joinedPieces = pieces.filter(within(joined.nodes));
const kept = joinedPieces.filter(within(largestConnected(joinedPieces, true).nodes));

// ---------------------------------------------------------------- join pieces into edges between junctions

const at = new Map(); // node id -> pieces touching it
for (const piece of kept) {
  for (const node of [piece.from, piece.to]) at.set(node, [...(at.get(node) ?? []), piece]);
}

/** True for a plain bend: exactly two pieces of the same road, so no junction is needed there. */
function isBend(node) {
  const [p, q, more] = at.get(node);
  if (!q || more) return false;
  const same = p.road.roadClass === q.road.roadClass && p.road.ref === q.road.ref && p.road.oneWay === q.road.oneWay;
  return same && (!p.road.oneWay || (p.to === node) !== (q.to === node));
}

const index = new Map(); // OSM node id -> position in the nodes list
const edges = [];
const used = new Set();
const nodeIndex = (id) => index.get(id) ?? (index.set(id, index.size), index.size - 1);
const round = (value, digits) => Number(value.toFixed(digits));

for (const start of at.keys()) {
  if (isBend(start)) continue;
  for (const first of at.get(start)) {
    if (used.has(first) || (first.road.oneWay && first.from !== start)) continue;
    let node = start;
    let piece = first;
    let length = 0;
    const line = [position.get(start)];
    while (true) {
      used.add(piece);
      length += piece.km;
      node = piece.from === node ? piece.to : piece.from;
      line.push(position.get(node));
      if (!isBend(node)) break;
      piece = at.get(node).find((other) => other !== piece);
    }
    edges.push({
      from: nodeIndex(start),
      to: nodeIndex(node),
      km: round(length, 4),
      roadClass: first.road.roadClass,
      ref: first.road.ref,
      oneWay: first.road.oneWay,
      points: simplify(line).map((p) => [round(p.lat, 5), round(p.lon, 5)]),
    });
  }
}

// ---------------------------------------------------------------- hospitals and place names

const located = (e) => ({ latitude: round(e.lat ?? e.center.lat, 6), longitude: round(e.lon ?? e.center.lon, 6) });
const osmId = (e) => `osm-${e.type}-${e.id}`;
const allHospitals = raw.elements.filter((e) => e.tags?.amenity === 'hospital');
const hospitals = allHospitals
  .filter((e) => !EXCLUDED_HOSPITALS.has(e.id))
  .map((e) => ({
    id: osmId(e),
    name: HOSPITAL_NAMES.get(e.id) ?? (e.tags.name ?? 'Unnamed hospital').replace(' ,', ', '),
    ...located(e),
  }));
const places = raw.elements
  .filter((e) => e.tags?.place && e.tags.name)
  .map((e) => ({ name: e.tags.name, kind: e.tags.place, ...located(e) }));

// ---------------------------------------------------------------- write

const about = {
  source: 'OpenStreetMap, through the Overpass API (https://overpass-api.de)',
  licence: 'Open Database Licence (ODbL) 1.0, https://www.openstreetmap.org/copyright',
  attribution: 'Map data from OpenStreetMap contributors, ODbL',
  downloaded: raw.osm3s.timestamp_osm_base,
  boundingBox: BOX,
};
/** One record per line, so changes are easy to see in git. */
const lines = (records) => '[\n' + records.map((record) => '    ' + JSON.stringify(record)).join(',\n') + '\n  ]';
function write(name, lists) {
  const body = Object.entries(lists).map(([key, records]) => `  "${key}": ${lines(records)}`);
  const content = `{\n  "about": ${JSON.stringify(about)},\n${body.join(',\n')}\n}\n`;
  writeFileSync(join(OUT, name), content);
  console.log(`${name}: ${(content.length / 1024).toFixed(0)} KB`);
}
const nodes = [...index.keys()].map((id) => {
  const { lat, lon } = position.get(id);
  return { id: `osm-node-${id}`, latitude: round(lat, 5), longitude: round(lon, 5) }; // same rounding as the road shapes
});
write('roads.json', { nodes, edges });
write('hospitals.json', { hospitals });
write('places.json', { places });

const row = (label, list) => console.log(`${label}: ${totalKm(list).toFixed(1)} km`);
console.log(`Data as of ${about.downloaded}`);
row('Roads inside the box', pieces);
row(`Dropped, not connected to the main network (${joined.parts - 1} separate parts)`, pieces.filter((p) => !joinedPieces.includes(p)));
row('Dropped, one-way stubs that cannot be entered and left', joinedPieces.filter((p) => !kept.includes(p)));
row('Kept', kept);
console.log(`Network: ${nodes.length} nodes, ${edges.length} edges, ${edges.reduce((n, e) => n + e.points.length, 0)} points`);
const byClass = {};
for (const p of pieces) (byClass[p.road.roadClass] ??= [0, 0])[0] += p.km;
for (const p of kept) byClass[p.road.roadClass][1] += p.km;
for (const [name, [all, left]] of Object.entries(byClass)) console.log(`  ${name}: kept ${left.toFixed(1)} of ${all.toFixed(1)} km`);
console.log(`Hospitals: ${hospitals.length} of ${allHospitals.length}. Named places: ${places.length}`);
