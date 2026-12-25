# Overnight log, 25 December 2026

The user gave a temporary exception to section 2B of `CONTRACT.md`: until **8:00 AM IST on 25 December 2026**, work continues through the gates without waiting for approval. Each gate report is written here instead. Everything else in the contract still applies. After 8:00 AM, work stops at the next gate and approval is needed again.

## Stop-and-ask items waiting for the user

1. **May the old page files be deleted?** `frontend/src/pages/user/*`, and `VolunteerSelectPage`, `OffersPage` and `ActiveAssignmentPage` in `frontend/src/pages/volunteer/`, are no longer used by the app. They are left in place, and nothing else depends on the answer.
2. **Answered by the user on 25 December: keep the volunteer's answer.** The question was: whose answer should count when the reporter and the volunteer disagree? The volunteer's newest answer always counts, even if the reporter answers later. So if the volunteer said "breathing" or "not trapped" and the reporter then says the opposite, the breathing alert stays off and Meet stays allowed. This also applies after that volunteer has left the incident. Changing it would change a safety rule, so the rule is unchanged. What was added is a red alert that tells the dispatcher about the reporter's later, worse answer.
   - **Not chosen:** letting the worse of the two newest answers count until the volunteer answers again.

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


### G4: the whole demo works end to end (25 December, 2:35 AM IST)

**1. What was built**

P1 to P4 are merged into `hack/meet-ambulance`, one at a time, with all tests and the frontend build run after each. The four worktrees are removed.

| Commit | What it does |
|---|---|
| `b685e40`, `4f624cc`, `883034e`, `14c5144` | The four merges |
| `2b4f573` | Connects the parts, closes two safety gaps, moves the demo volunteers onto roads |
| `c9941af` | Moves the demo to a fairer place, fixes the volunteer page |
| The commit with this report | Small page fixes and the checked demo script |

**2. How it works: the demo from start to finish**

```
Dispatcher (MOCK)      Reporter            Volunteer            Ambulance (made-up position)
create incident  --->  link by mock SMS
                       "Do not move them"
                       four answers  --->  link by mock SMS
                                           accept, arrive,
                                           check the answers
compare, confirm by voice, send Meet --->  "Drive to the        "Go to the
                       "Got it"            meeting point"       meeting point"
```

- **The two safety gaps from G3 are closed.** After a change of place, the volunteer must tap "I have arrived" again. An earlier volunteer's "not trapped" no longer allows Meet. The code is in `MeetCheckService` and `DispatchService`.
- **The old report and volunteer pages can no longer be opened.** `/user/request` leads to the new report page, and other old addresses to the home page.

**3. Tests**

- Backend: 101 tests, 0 failed. `DemoScenarioTest` is new. It runs the demo with the real map and the real demo data.
- Frontend: build passes, and lint shows only the 2 warnings that were there before.
- The packaged app started on Java 21, and I clicked through the demo in a browser, using phone-sized pages. These worked: the 30-second offer, Hindi in the middle of the questions, "trapped" blocking Meet, sending Meet to all three pages, "Victim is worse", the warning about a missing "Got it", a changed place, and "Do not move them. Call 112." when the server stops.

**4. What you can try**

In one terminal, from the project folder:

`$env:DISPATCHER_PIN="<choose-a-pin>"; $env:PUBLIC_BASE_URL="http://localhost:5173"; .\mvnw.cmd spring-boot:run`

In a second terminal: `cd frontend; npm ci; npm run dev`

Open http://localhost:5173/dispatcher and enter your PIN. Then follow `docs/DEMO.md`. Q3 will turn this into one command.

**5. Found and fixed while clicking through**

- After "I have arrived", the four questions could be off the screen. The page now goes back to the top at each new stage.
- **My first demo place was unfair.** The map has no crossing there, so the ambulance had to drive on and turn back, about 3 km each way. That made Meet look better than it should. The new place has no such detour. The simulator will measure how much missing crossings matter overall.

**6. Mocked, untested or broken**

- Mock and labelled as mock: dispatcher console, SMS, volunteers, ambulance positions.
- The demo place was chosen because Meet is suggested there. It is not a typical result.
- At the demo place, Direct reaches the hospital in 33 minutes and Meet in 36. Expect a question about this.
- Not tested: a real phone, real GPS, PostgreSQL, several people using it at once.
- The page files from before the hackathon are still in `frontend/src/pages/user` and `frontend/src/pages/volunteer`, but nothing uses them.

**7. For you to decide**

May I delete those unused old page files? The contract says to ask before deleting anything outside Superset, so I have left them.

**8. Next: Q1 to Q4.** The simulator, audio and offline support, the one-command run, and an independent review.


### G5: simulator, offline, packaging and review merged (25 December, 3:15 AM IST)

**1. What was built**

| Step | Commits | What it does |
|---|---|---|
| Q1 | `b8fa119`, merge `6b8089f` | The simulator and its committed results |
| Q2 | `aa514b2`, `09fb385`, merge `92496ea` | Offline phone pages, recordings if the files exist, text message fallback |
| Q3 | `29233e3` to `efdff87`, merge `7542c4c` | One command to run the app, a script for the submission ZIP, licence texts |
| Q4 | No commits: read-only review | 14 findings |
| Lead | `5477062`, `23d64bb`, and the alert commit after it | Fixes for the findings |

The four worktrees are removed.

**2. The most important result: Meet changes little for a typical crash**

Simulated, 2,000 made-up crashes, 75 volunteers in the area. The settings were written down before the first run.

| Median minutes after the report | Wait | Meet | Direct |
|---|---|---|---|
| First helper arrives (ambulance alone: 21.6) | 10.6 | 10.6 | 10.8 |
| Paramedic reaches the victim | 21.6 | 20.9 | 26.5 |
| Victim reaches a hospital | 39.9 | 37.9 | 34.2 |

- Meet was suggested in **11.3%** of crashes. There, paramedic contact came 7.8 minutes sooner (median).
- In **96.9%** of those crashes, driving straight to hospital would have got there sooner than Meet. In a third of them, even before Meet reached a paramedic.
- The clear gain is a first helper after about 11 minutes instead of 22. It comes from sending a volunteer at all, not from Meet.
- Meet helps more when the ambulance is late: suggested in 54% of crashes with 20 minutes of extra delay.

**3. How it works: one crash in the simulator**

```
random place on a road --> nearest ambulance base by driving time
                       --> 75 random volunteers, asked in the app's order, each says yes half the time
                       --> the app's own Wait / Meet / Direct calculation --> one row in main.csv
```

- **Offline:** a *service worker* is a small program the browser keeps for a page. It saves the page files, so a link that was opened once also opens without a network. Answers wait on the phone and are sent later.
- **One command:** `scripts\run.cmd` checks for Java 21, builds the pages and server into one file if something changed, and starts it.

**4. Tests, with real results**

- Backend: **170 tests, 0 failed**. Frontend build and lint pass, with the same 2 warnings as before.
- Simulator: I ran it again. All four result files were identical to the committed ones, byte for byte.
- ZIP: unpacked into a new folder with a space in its name, and started with `scripts\run.cmd`. Only Java 21 was available to it. It answered after about 75 seconds with downloads already saved. The first run ever took about 8 minutes.
- 60 reports sent at the same moment: all accepted in 1.1 seconds. Before the fix, 47 of 60 failed.
- 19 page checks in real Chrome, driven by a script, against the packaged app: all passed. They cover sending Meet to all three pages, the new alerts, reloading without a network, and restarting the server.

**5. Review findings**

| Finding | Now |
|---|---|
| No alert if the victim turns out to be trapped after Meet was sent | Fixed: red alert, also in the list |
| Pages kept an old "drive the victim" after their link stopped working | Fixed |
| Meet possible for a place the volunteer never went to | Fixed |
| Meet possible after a volunteer lost their verification | Fixed |
| Meet could overwrite another dispatcher's Stay unnoticed | Fixed: refused, and the boxes are empty again |
| A cancelled incident did not reach the volunteer properly | Fixed: they must tap "Got it" |
| Ten reports at once froze the server for 30 seconds | Fixed |
| "I can help" could flood one phone | Fixed: once per volunteer and incident |
| Other websites could call the API from a browser | Fixed |
| An old edit form could leave a volunteer busy for good | Fixed |
| Rules without a test | Tests added |
| The volunteer's better answer hides the reporter's later, worse one | **Partly:** the dispatcher now gets an alert. The user decided to keep the rule, see item 2 above |
| Wrong PINs can be tried without limit | **Not fixed.** Use a long PIN with a public tunnel |
| Response times could reveal whether a number is registered | **Not fixed.** The documents no longer claim otherwise |

I also found that the dispatcher's red alerts scrolled out of view. They now stay at the top.

**6. What you can try**

`.\scripts\run.cmd`, then open http://localhost:8080. The PIN is in the terminal. On this computer npm's shared folder is broken, so first run `$env:npm_config_cache = "$env:TEMP\npm-cache"`. Results: `results/summary.md`.

**7. Mocked, untested or broken**

- Mock: the SMS number and delivery, volunteers, ambulance positions, the dispatcher console.
- Offline mode does not work in the Claude app's built-in browser. Use Chrome.
- After a reload without a network, a location chosen offline is lost.
- Not tested: a real phone, real GPS, a tunnel, PostgreSQL, Mac and Linux, real recordings, Java 25 or newer.
- The Hindi text is unchecked.

**8. Next: S3.** README results from the committed run, final demo script, final checks.

### G6: final report (25 December, 3:21 AM IST)

**1. The contract's checklist (section 9)**

| Item | Result |
|---|---|
| One command runs the app from a clean clone | Yes, on Windows with Java 21. Not tried on Mac or Linux |
| All tests pass | Yes: 170 of 170 in a clean clone |
| Demo works end to end, with steps in `docs/DEMO.md` | Yes, in Chrome. The clicks take 37 of the 70 seconds. **Not timed with a person speaking** |
| Simulator reproduces the README numbers | Yes. A run in a clean clone changed no file, and a script compared the README with the results |
| README has all eight sections | Yes. Some parts are TODO for the team, see below |
| A script builds the submission ZIP, and the unzipped copy runs | Yes. It holds no `.git`, `node_modules`, `target` or local data |
| Final report | This one |

**2. What was built**

The app from accident report to handover: reporter, volunteer, ambulance and dispatcher pages, dispatch with expiring offers, road routing on a saved map, the Wait, Meet and Direct comparison, English and Hindi, offline pages, a simulator with committed results, one command to run it, and a ZIP script. G2 to G5 above have the details.

**3. What was mocked**

The dispatcher console, all SMS, the volunteers and their numbers, the ambulance bases and positions. All are labelled in the app and in the README.

**4. What was cut**

The stretch items: several offers at once, and live positions. I recommend leaving them out. They add risk close to the deadline and would not change the main result.

**5. What is untested or weak**

- A real phone, real GPS, a phone tunnel, Mac and Linux, PostgreSQL, real recordings, Java 25 or newer.
- The Hindi wording, and the four questions and rules, which no doctor or paramedic has checked.
- Wrong PINs can be tried without limit.
- **The idea itself:** in the simulation, Meet changes little for a typical crash, and Direct usually reaches a hospital sooner. Prepare an answer to "why not drive straight to hospital?".

**6. What only the team can do**

- Answer question 1 at the top of this file. Question 2 is answered.
- Field interview, timings of real people answering the four questions, team names and roles, video, pitch deck, and a licence for the project's own code.
- Have a fluent speaker check the Hindi. Record the audio if you want it (`frontend/public/audio/README.md`).
- Try the app once on a real phone.
- Nothing has been pushed. `main` is unchanged at `01c03ad`.
- The ZIP holds every committed file, including `CONTRACT.md` and this log. Decide if you want those in the submission.
- **After any change, make the ZIP again.** Code freeze: 26 December, 12:00 noon IST.
