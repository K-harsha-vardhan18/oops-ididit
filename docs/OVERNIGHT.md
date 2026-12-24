# Overnight log, 25 December 2026

The user gave a temporary exception to section 2B of `CONTRACT.md`: until **8:00 AM IST on 25 December 2026**, work continues through the gates without waiting for approval. Each gate report is written here instead. Everything else in the contract still applies. After 8:00 AM, work stops at the next gate and approval is needed again.

## Stop-and-ask items waiting for the user

None so far.

## Gate reports

### G2: S1 foundation finished (25 December, 1:40 AM IST)

**1. What was built**

| Commit | What it does |
|---|---|
| `0227370` | A fresh clone can build the backend. Adds the missing Maven file and a start script for Mac and Linux |
| `5422761` | The app uses H2, a small database that runs inside it. PostgreSQL is now optional |
| `5c44120` | Superset removed from the backend, frontend and README |
| `1267593` | npm packages updated; known vulnerabilities went from 20 to 0 |
| `41ffff7` | The foundation: data model, settings, demo data, English text, page addresses, and `docs/INTERFACES.md` |

**2. How it works**

Nothing new can be used on screen yet. S1 fixes what each part will send to the others, so four parts can be built at once. Example of how they will connect:

```
Reporter page (P3) --"trapped: no"--> server endpoint (P1) --> database
                                            |
Dispatcher page (P3) <--Wait/Meet times-- RendezvousService (P2)
All wording: en.ts (lead) and hi.ts (P4)
```

The endpoints exist but answer "Not built yet" (HTTP 501). Travel times come from a stub, which is simple stand-in code that uses straight lines. P2 replaces it.

**3. Tests and commands, on a fresh clone with Java 21**

| Check | Result |
|---|---|
| `./mvnw package` | 27 tests run, 0 failed (23 existing, 4 new) |
| `npm ci` and `npm run build` | Passed, 0 known vulnerabilities |
| Starting the packaged app with no database installed | Started in 7 seconds and returned the five demo volunteers |

**4. What you can try**

`.\mvnw.cmd spring-boot:run`, then `npm install` and `npm run dev` in `frontend`, and open http://localhost:5173/admin/volunteers. You should see five volunteers named "Demo ...".

**5. Mocked, untested or broken**

- Every new page and endpoint is a placeholder.
- Demo volunteers and the ambulance base are made up.
- The old request and volunteer pages still work, without a PIN. P1 adds it.
- The PostgreSQL profile has not been tested.

**6. Decisions for you to check** (details in `docs/INTERFACES.md`)

- Meet stays disabled until someone has answered the trapped question. The contract only says to disable it if the answer is worse.
- The volunteer's answer replaces the reporter's for the same question.
- Meet can be sent only after the volunteer has tapped "I have arrived".
- "I can help" sends a link to the registered number, and the volunteer accepts there. That stops someone from using another person's number.

**7. Next:** P1 to P4 in parallel, under the overnight exception.


### G3: P1 to P4 finished, not yet merged (25 December, 2:15 AM IST)

**1. What was built** (each part is on its own branch, `hack/meet-ambulance-p1` to `-p4`)

| Part | What it is for | Commits |
|---|---|---|
| P1 Dispatch engine | Asks volunteers one at a time, expires unanswered offers, enforces the safety rules, and serves every page | `577a3ae`, `2581299`, `a5168ed` |
| P2 Map and routing | Real roads around Rairakhol from OpenStreetMap, road travel times, and the Wait/Meet/Direct comparison | `0be91bf`, `8c8872c` |
| P3 Screens | Reporter, volunteer, ambulance, dispatcher, mock SMS and volunteer admin pages | `ffe1683`, `3e66c47`, `cbd0b16`, `cdcda6d` |
| P4 Words and documents | Hindi for all 92 messages (unverified), demo script, README sections 1, 2, 3 and 5 | `ee4e5d3`, `5945433`, `bd20d20` |

**2. How it works: one example**

```
Reporter page --answers--> IncidentService --> H2 database
                                |
                        DispatchService --offer--> mock SMS --> Volunteer page
                                |
Dispatcher page <-- MeetCheckService <-- RoadRendezvousService <-- road map
      |
      +--Stay or Meet--> NoticeService --> all three pages, each must tap "Got it"
```

1. A crash is reported. `DispatchService` picks the ambulance base with the shortest drive, then looks for a volunteer.
2. It asks first the drivers who would arrive before the ambulance, nearest first. Each has 30 seconds.
3. The volunteer accepts, arrives, and checks the four answers.
4. `RoadRendezvousService` tries each junction on the volunteer's route towards the ambulance, and keeps the one where the two would meet soonest.
5. The dispatcher sees the three times on a map. Meet is greyed out if a safety rule fails. The server checks the rules again when the button is pressed.

**3. Tests, run again by the lead on each branch**

| Part | Pass test | Result |
|---|---|---|
| P1 | M2: expiry, reject, late accept, concurrent accept, unverified, nobody available | Passed. 73 tests, 0 failed |
| P2 | M3: hand-worked example on a tiny map | Passed. 53 tests, 0 failed |
| P3 | Builds, and every screen reachable with mock data | Build and lint passed. The worker walked through the screens in a browser |
| P4 | Every message has English and Hindi | Passed. 92 of 92, and the build fails if one is missing |

**4. What you can try**

In `../oops-worktrees/p3/frontend`, run `$env:VITE_USE_MOCK_API="true"; npm run dev` and open http://localhost:5173. The mock PIN is 1234. This uses made-up answers, not the server.

**5. Mocked, untested or broken**

- The four parts have not run together yet.
- There are no automated tests for the screens.
- Nothing has been tried on a real phone.
- If every volunteer lets their offer expire, nobody is asked again until one becomes available. The reporter is told to call 108 or 112.
- There is no limit on PIN guesses.

**6. Early sign about the main claim (not a result)**

A rough check tried 303 crash places, each with volunteer drivers within 3 km. Meet was suggested for at least one volunteer position at 90 of them, and for about 6% of all crash and volunteer pairs. Gains were largest on side roads far from the made-up bases. Direct was often about as fast as Meet. The simulator will give the real numbers.

**7. For you to check or decide**

- **Rah-Veer reward:** the official guidelines run only until 31 March 2026, and we found no extension. The README says so.
- **Good Samaritan law:** it is unclear whether section 134A covers a volunteer sent by a dispatcher. The README lists this as a question for a lawyer.
- **Two contract links did not work:** the Aapda Mitra page is gone, and the Rah-Veer link does not open the PDF. We cite official replacements.
- **`react-leaflet` licence:** Hippocratic License 2.1, which adds human-rights conditions. It was already in the app.
- **Hindi:** needs a fluent speaker.

**8. Next: S2.** Merge the four parts, connect the screens to the real server, and run the demo scenario. The lead will also close two safety gaps the screens worker found:

- After a change of volunteer, the new one must answer the trapped question again before Meet is allowed.
- After a change of place, the volunteer must tap "I have arrived" again.

