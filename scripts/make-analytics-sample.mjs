// Writes the MADE-UP incidents behind the analytics page: frontend/src/data/analytics-sample.json
//
// The times come from the simulator's committed crashes, so they fit the map. The file is the one with the old
// asking order: the page shows made-up examples, so they were not made again when the order changed.
// Dates, alerts, how many volunteers say yes and how that grows over the year are invented here.
// The random numbers have a fixed seed: running this again gives the same file.
//
// Run from the repository folder: node scripts/make-analytics-sample.mjs
import { readFileSync, writeFileSync } from 'node:fs'

const SEED = 2027
const WEEKS = 48
const DAYS = WEEKS * 7
const LAST_DAY = '2026-12-26'
const INCIDENTS_PER_DAY = 3.5
/** Invented chance that a Meet the app suggests is approved by the dispatcher. */
const MEET_APPROVED = 0.85
/** Invented chance of each alert, in the order of ALERTS in src/utils/analytics.ts. */
const ALERT_CHANCE = [0.11, 0.09, 0.06, 0.04]
const MEET_PROBLEM_CHANCE = 0.12

const random = mulberry32(SEED)
const { places } = JSON.parse(readFileSync('data/map/places.json', 'utf8'))
const crashes = shuffle(readCrashes('results/one-at-a-time/main.csv'))

const rows = []
for (let day = 0; day < DAYS; day++) {
  for (let left = poisson(INCIDENTS_PER_DAY); left > 0; left--) rows.push(incident(day))
}

const about = {
  madeUp: true,
  note: 'MADE UP. No real incident. Written by scripts/make-analytics-sample.mjs. Do not edit by hand.',
}
const text = `{
"about": ${JSON.stringify(about)},
"lastDay": "${LAST_DAY}",
"days": ${DAYS},
"places": ${JSON.stringify(places.map((place) => place.name))},
"columns": ["day", "place", "offers", "stage", "alerts", "firstHelper", "paramedic", "hospital", "waitParamedic", "waitHospital", "directHospital"],
"rows": [
${rows.map((row) => JSON.stringify(row)).join(',\n')}
]
}
`
writeFileSync('frontend/src/data/analytics-sample.json', text)
console.log(`${rows.length} made-up incidents over ${DAYS} days`)

function incident(day) {
  const crash = crashes.pop()
  if (!crash) throw new Error('Not enough simulated crashes')
  // Sign-ups grow over the year, so more incidents find a volunteer.
  const accepted = random() < 0.55 + 0.35 * (day / DAYS)
  const unanswered = Number(crash.offers_unanswered)
  const stage = accepted ? stageOf(crash) : 0
  const meet = stage === 4
  const minutes = (column) => Math.round(Number(crash[column]) * 10) / 10

  let alerts = 0
  ALERT_CHANCE.forEach((chance, bit) => {
    if (random() < chance) alerts |= 1 << bit
  })
  if (random() < MEET_PROBLEM_CHANCE && meet) alerts |= 1 << ALERT_CHANCE.length

  return [
    day,
    nearestPlace(Number(crash.latitude), Number(crash.longitude)),
    accepted ? unanswered + 1 : unanswered + 2,
    stage,
    alerts,
    accepted ? minutes('wait_first_helper_min') : minutes('ambulance_arrival_min'),
    minutes(meet ? 'meet_contact_min' : 'wait_contact_min'),
    minutes(meet ? 'meet_hospital_min' : 'wait_hospital_min'),
    minutes('wait_contact_min'),
    minutes('wait_hospital_min'),
    minutes('direct_hospital_min'),
  ]
}

/** How far the incident got: 1 accepted, 2 first on scene, 3 can transport, 4 Meet sent. */
function stageOf(crash) {
  if (crash.group === 'NO_VOLUNTEER_COULD_HELP') return 1
  if (crash.group === 'VOLUNTEER_MAY_NOT_DRIVE') return 2
  return crash.group === 'MEET_SUGGESTED' && random() < MEET_APPROVED ? 4 : 3
}

function nearestPlace(latitude, longitude) {
  const shrink = Math.cos((latitude * Math.PI) / 180)
  const distances = places.map((place) =>
    Math.hypot(place.latitude - latitude, (place.longitude - longitude) * shrink),
  )
  return distances.indexOf(Math.min(...distances))
}

function readCrashes(file) {
  const [head, ...lines] = readFileSync(file, 'utf8').trim().split(/\r?\n/).map(cells)
  return lines
    .map((line) => Object.fromEntries(head.map((name, i) => [name, line[i]])))
    .filter((crash) => !crash.left_out_reason)
}

function cells(line) {
  return Array.from(line.matchAll(/(?:^|,)(?:"([^"]*)"|([^,]*))/g), (m) => m[1] ?? m[2])
}

function shuffle(list) {
  for (let i = list.length - 1; i > 0; i--) {
    const j = Math.floor(random() * (i + 1))
    ;[list[i], list[j]] = [list[j], list[i]]
  }
  return list
}

function poisson(mean) {
  let count = 0
  for (let p = random(); p > Math.exp(-mean); p *= random()) count++
  return count
}

function mulberry32(seed) {
  return () => {
    seed = (seed + 0x6d2b79f5) | 0
    let t = Math.imul(seed ^ (seed >>> 15), 1 | seed)
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296
  }
}
