# Map data

Roads, hospitals and made-up ambulance bases for the demo area around Rairakhol, Odisha: latitude 20.90 to 21.25, longitude 84.10 to 84.75. The app reads these files at startup, so it needs no internet for the map.

| File | What it holds | Real or made up |
|---|---|---|
| `roads.json` | 909 nodes (junctions and road ends) and 1,081 road stretches, 759 km | OpenStreetMap |
| `hospitals.json` | 6 hospitals | OpenStreetMap |
| `places.json` | 8 town and village names, used to describe meeting points | OpenStreetMap |
| `ambulance-bases.json` | 3 ambulance bases | **Made up** |
| `fetch-osm.mjs` | The script that made the first three | – |

**Source and licence:** © OpenStreetMap contributors, Open Database Licence (ODbL) 1.0, https://www.openstreetmap.org/copyright. Downloaded through the Overpass API on 25 December 2026 (IST). The exact time of the data is in each file under `about.downloaded` (UTC).

**To download again:** `node data/map/fetch-osm.mjs` (Node 18 or newer, no packages). New data can change the numbers above, the tests in `RealMapTest` and the simulator results.

## What the script does

1. Asks for roads of class trunk, primary, secondary, tertiary, unclassified and residential, and for hospitals and place names. Tracks and paths are left out.
2. Cuts roads at the edge of the area.
3. Keeps only the largest network in which every place can reach every other, respecting one-way roads. Of 844.1 km, it drops 79.2 km in 14 parts that are not connected inside the area, and 5.5 km of one-way stubs.
4. Joins small pieces into stretches between junctions. Lengths are measured first; then the shape is simplified by up to 10 metres.

## Hospitals

OpenStreetMap has 7 places tagged as hospitals here. The map does not say what any of them can treat, and nobody has checked that they are open.

| Place | Decision |
|---|---|
| Kiddo Home | Left out. The name does not suggest a general hospital and nothing else in the data does. Its only support is the hospital tag, from "Local Knowledge" |
| Government Hospital, Angapada | Kept, but also tagged `healthcare=centre`, so it may be a smaller health centre |
| "Government Hospital" (node 7713411920) | Kept. Shown as "Government Hospital, Pipalabahal", because its address in the data names Pipalabahal |
| Lakra Didi Hospital | Kept. Its source is "Local Knowledge", not a government list |
| Jujumara, Handapa, Rairakhol | Kept. From a government open-data list, according to their `source` tag |

Names keep the spelling in the data, apart from one misplaced space.

## Ambulance bases (made up)

No real ambulance positions were used. The rule was chosen before any Wait or Meet time was calculated: one base on the road beside each government hospital within 2 km of NH55. That gives Rairakhol, Jujomura and Handapa.

## Known gaps

- **Crossing points on NH55.** Almost all of NH55 here is mapped as two one-way carriageways, with few links between them. The app follows the map strictly, so reaching the other side can mean a detour of several kilometres (the longest stretch without any junction is 6.9 km). Real gaps in the median may be missing from the map. This lengthens both Wait and Meet times.
- **The edge of the area.** Hospitals, bases and roads outside it are ignored, although they may be closer to a crash near the edge.
- **Missing roads.** Village roads may not be mapped. A place off the road is joined to the nearest road by a straight line at an assumed 10 km/h, up to 5 km.
- **Speeds are assumptions**, in `src/main/resources/travel-speeds.yml`. No speed limits are recorded for these roads in the data.
