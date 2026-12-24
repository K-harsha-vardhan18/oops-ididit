# Plan

How we will build what `CONTRACT.md` asks for. The contract wins if the two disagree. Exact fields and endpoints will be in `docs/INTERFACES.md` (step S1).

## How the parts fit together

```
 Reporter page ----+                                   +--> Mock SMS outbox
 Volunteer page ---+--> Spring Boot server ------------+
 Ambulance page ---+     |  incidents, offers, answers |
 Dispatcher       -+     |                             +--> H2 database (inside the app)
 console (PIN)           v
                   RendezvousService --> TravelTimeService --> road network file
                         ^                                     (OpenStreetMap)
                         |
                   Simulator (same calculation, no web pages)
```

Pages ask the server for news every 2 seconds. That is simpler than a live connection and is enough for a demo.

## Main decisions

| Topic | Decision | Why |
|---|---|---|
| Incident | Extend the existing `HelpRequest` and `Assignment` | Keeps the current code and tests useful |
| Links | A long random token for each reporter, offer and ambulance link | Each link opens only its own incident |
| Dispatcher PIN | Read from `DISPATCHER_PIN`. If it is not set, the app makes one at startup and prints it in the terminal | One command still works, and no PIN is stored in the repository |
| Old endpoints | Kept, but lists and admin actions need the PIN | Nothing outside Superset is deleted |
| Offers | One active offer per incident. A job checks for expired offers every second, and accepting also checks the time | A late accept is refused even if the job has not run yet |
| Two accepts at once | Lock the incident row while accepting | Only one can win; the other gets HTTP 409 |
| Hub and speciality | Kept as information, no longer used to choose volunteers | The contract orders by tier and road travel time |
| Ambulance | The made-up base with the shortest road time to the crash | No real ambulance data is available |
| Map area | Around Rairakhol, Odisha, on NH-55 (latitude 20.90 to 21.25, longitude 84.10 to 84.75) | Long rural highway, few hospitals, small network |
| Map without internet | Draw the committed roads ourselves, with online map images as an extra layer | The demo does not depend on another website |
| Map script | Node.js, in `data/map/` | Python is not installed here; Node already is |
| One-command run | Maven downloads its own copy of Node to build the pages | The user needs only Java 21, plus internet for the first run |
| Phone numbers | Obviously fake, such as `0000000001` | They cannot reach a real person |

### Map check, 25 December 2026

OpenStreetMap's Overpass service answered. The chosen area has 951 road pieces (about 950 km), including 163 marked NH55, and 7 places tagged as hospitals. One of those, "Kiddo Home", may not be a hospital, so P2 must review the list. OpenStreetMap does not tell us which ones can treat serious injuries.

## How Wait, Meet and Direct are compared

All times are minutes after the crash is reported.

- **Wait:** dispatch delay + ambulance drive to the crash = paramedic contact. Then loading + drive to hospital.
- **Meet:** the volunteer responds and drives to the crash, the dispatcher decides, and the victim is loaded. The volunteer then drives towards the ambulance. Contact is when the later of the two reaches the meeting point. Try each junction on the route and keep the earliest contact. Then transfer + drive to hospital.
- **Direct:** the volunteer loads the victim and drives to hospital. Shown for comparison only.

The contract does not list the dispatcher's decision time. I will add it as a configurable assumption, because leaving it out would make Meet look better than it is.

## Steps

| Step | Result | Gate |
|---|---|---|
| S1 | H2, Superset removed, demo data, clean-clone fix, `INTERFACES.md`, compiling stubs | G2 |
| P1–P4 | Dispatch engine; map and routing; screens; Hindi and documents | G3 |
| S2 | All parts merged; demo scenario works | G4 |
| Q1–Q4 | Simulator; offline and SMS; packaging; review | G5 |
| S3 | Fixes, README results, final checks | G6 |

S1 commits, kept separate so another idea can reuse them: (1) build fixes, (2) H2, (3) Superset removal, (4) everything specific to this idea.

### Who takes the newer M4 items

| Item | Server | Screen |
|---|---|---|
| Mock SMS outbox, cancel and change, acknowledge again, "Victim is worse" | P1 | P3 |
| Tier, language, `verified` and what was checked | P1 | P3 |
| "Accident" button and "I can help" | P1 | P3 |
| English text, including duties by tier | – | lead, in S1 |
| Hindi text | – | P4 |

`frontend/src/types/` and the English text file belong to the lead. `data/map/` is outside the normal resources folder, so S1 will set up the build to include it.

### Existing tests that will change

`DispatchServiceTest` checks ordering by hub, which M2 replaces. P1 will update those tests and explain why in the commit message.

## Time

Code freeze is 26 December, 12:00 noon IST. These are cut-off times for the team, not estimates:

| By | If not reached |
|---|---|
| G3 approved by 25 December, 4 PM | Drop the stretch work |
| G4 approved by 25 December, 10 PM | Drop the stretch work, then audio, offline screens and the SMS fallback (M6) |
| G5 approved by 26 December, 8 AM | Fix only faults that break the demo, tests or safety rules |

The simulator and README (M5) are never cut. The English/Hindi switch is part of M4 (must), so the Hindi text stays even if the rest of M6 is dropped.

## Risks

- **The claim may fail.** The simulator may show little or no gain. We report that as it is.
- **Speeds are assumptions.** Results depend on them, so the simulator report will say so clearly.
- **The "Call 112" button is real.** On a phone it can open the dialler. Nobody should complete a call while testing or filming.
- **Map data changes.** We commit a copy with its download date.

## Needed from the team

- Someone to check the Hindi text, and to record audio clips if M6 goes ahead
- The field interview
- Real timings of people answering the four questions
- Team names and roles, and the demo and pitch links
- A doctor or paramedic review, if possible. Until then the README says there has been none
