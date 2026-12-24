# Build contract: Meet the Ambulance

For Claude Code, working in the `oops-ididit` repository.

## 1. Goal

Turn the existing volunteer dispatch app into a proof of concept for the Road Safety Hackathon 2027, Theme 3 (Emergency Care that Saves Crash Victims).

The claim to test: on rural roads, a nearby volunteer can reach a crash victim before the ambulance and, when a dispatcher approves it, drive the victim to meet the ambulance. This may shorten the time to paramedic care.

The claim is unproven. The simulator (section 7) tests it. Report whatever it shows, including no gain.

**Deadline:** Saturday 26 December 2026, 11:59 PM IST. **Code freeze:** 26 December, 12:00 noon IST.

## 2. Hard rules

1. Never invent a result, number, source, test outcome or team member. Numbers in the README come only from a committed run.
2. Never write medical or first-aid instructions beyond the text in section 6. The app never decides to move a victim; a dispatcher does.
3. Label every mock as a mock, in the UI and the README: dispatcher console, SMS, volunteers, ambulance positions.
4. Use only made-up personal data. No real names or phone numbers.
5. No passwords, keys or tokens in the repository.
6. Credit every library, dataset and map source with its licence. Road data is from OpenStreetMap (ODbL).
7. Keep existing tests passing. If a behaviour change makes one wrong, update it and say why in the commit message.
8. All work stays on the branches described in section 2A. `main` must not change.

**Stop and ask** before: changing the four questions or safety rules; adding a paid service or one needing an account; deleting anything outside the Superset integration; or continuing if map data cannot be downloaded.

## 2A. Branches: keep `main` untouched

The team has not fully settled on this idea. It must be possible to drop it and start another from a clean `main`.

**Setup, before changing any file**

```
git status                  # if there are uncommitted changes other than CONTRACT.md, stop and ask
git switch main
git pull --ff-only
git tag pre-hackathon
git switch -c hack/meet-ambulance
```

Commit `CONTRACT.md` as the first commit on the new branch.

**While working**

- Commit only to `hack/meet-ambulance` and its worker branches (`hack/meet-ambulance-p1`, `-p2`, and so on).
- Never commit to, merge into, rebase or reset `main`. Never force-push. Do not touch other people's branches.
- Check the current branch before every commit.
- Put worktrees outside the repository folder, in `../oops-worktrees/`. Remove each one after its branch is merged.
- Commit the H2 change and the Superset removal as two separate commits, apart from idea-specific code, so another idea can reuse them.
- Do not push unless asked. If asked, push only `hack/meet-ambulance`: `git push -u origin hack/meet-ambulance`.
- Do not open or merge a pull request into `main` unless asked.

**If the team changes idea** (the user decides, not you)

```
git switch main
git switch -c hack/<new-idea>
git cherry-pick <H2 commit> <Superset removal commit>   # optional
```

Leave `hack/meet-ambulance` in place so the team can return to it. Write a new contract for the new idea.

## 2B. Approval gates: ask before moving forward

Work one gate at a time. At each gate, **stop, report and wait**. Continue only when the user clearly approves in chat. Silence, a question or a partial answer is not approval.

| Gate | Stop after | Approval allows |
|---|---|---|
| G1 | S0 (baseline and plan) | S1 |
| G2 | S1 (foundation and interfaces) | P1–P4, in parallel |
| G3 | P1–P4 finished, not yet merged | S2 (integration) |
| G4 | S2 (demo scenario runs) | Q1–Q4, in parallel |
| G5 | Q1–Q4 finished | S3 (fixes and final checks) |
| G6 | S3 | Nothing more without a new request |

At each gate, report in plain language that someone who did not write the code can follow. Keep it short, but never skip items 1 and 2:

1. **What was built:** each new or changed part, what it is for, and the commits.
2. **How it works:** walk through one example from start to finish (who does what, what the system does in response, where the data goes), naming the main files involved. Add a small text diagram if parts talk to each other. Explain any technical term you use.
3. Tests and commands run, with their real results.
4. What the user can try now: the exact command, the steps to click through and what they should see.
5. What is mocked, untested or broken.
6. What the next step will change.
7. The question: "Shall I continue to <next step>?"

If a step built nothing runnable yet (such as the baseline or a plan), say so, and explain how the planned parts will work together. If the user asks how something works, answer before continuing; a question is not approval.

- One approval covers only the next row. Never carry it forward.
- Q1 may start early only if the user approves that when asked.
- Workers do not ask the user. They report to the lead.
- If the user asks for changes, make them, then ask again at the same gate.
- "Stop and ask" cases in section 2 still apply between gates.

## 3. Phase 0: baseline (do first)

- Set up the branch and tag as in section 2A.
- Run the backend tests (`mvnw.cmd test`) and the frontend build (`npm ci && npm run build`). Record the results in `docs/BASELINE.md`.
- Read the code, then write a short plan in `docs/PLAN.md`. Then stop at gate G1 (section 2B).

Known gaps in the current code, to confirm: unanswered offers never expire; urgency does not affect dispatch; unassigned requests are never retried; volunteers have no location (ranking is by hub, straight line); no access control.

## 4. Milestones

Milestones say **what** to build and how to check it. Section 10 says **in what order** and what can run at the same time. A milestone is done only when its pass test succeeds on the merged `hack/meet-ambulance` branch.

### M1: Runs anywhere (must)
- Embedded database (H2) by default; PostgreSQL only as an optional profile.
- Remove Superset from backend, frontend and README.
- Spring Boot serves the built frontend, so one command runs the whole app with only Java 21 installed. Provide a Windows and a Unix way to run it.
- Seed made-up demo data on startup.

**Pass:** a fresh clone starts with one documented command and the demo scenario works, with no database or Docker installed.

### M2: Dispatch that doesn't stall (must)
- Volunteer fields: `latitude`, `longitude`, `tier` (HELPER, FIRST_AIDER, TRANSPORTER), `verified`.
- Offer only to verified, available volunteers. Order: transporters who can arrive before the ambulance, then everyone else, each by road travel time.
- Offers expire after a configurable time (default 30 s), get status `EXPIRED`, and pass to the next volunteer.
- Accepting an expired or taken offer returns HTTP 409. Two accepts at once must not both succeed.
- Retry unassigned incidents when a volunteer becomes available.
- If nobody accepts, the reporter sees: "No volunteer yet. Stay here and call 108 or 112." The ambulance flow is never blocked.

**Pass:** automated tests for expiry, reject, late accept, concurrent accept, unverified volunteer and nobody available.

### M3: Meeting point (must)
- Commit a small road network for one rural area of Odisha that includes a national highway, taken from OpenStreetMap, with the script that produced it. Include hospitals and made-up ambulance bases.
- Road travel time by shortest path on that network. Speeds per road class live in one config file and are labelled as assumptions.
- `RendezvousService` compares:
  - **Wait:** ambulance comes to the victim, then drives to hospital.
  - **Meet:** volunteer drives the victim toward the ambulance; pick the meeting node on that route that gives the earliest paramedic contact.
  - **Direct:** volunteer drives to hospital (comparison only; never an app instruction).
- Include dispatch delay, volunteer response delay, loading and transfer times as configurable assumptions.
- Suggest Meet only if the volunteer is a transporter, arrives before the ambulance, paramedic contact improves by at least 5 minutes (configurable) and hospital arrival is not later than Wait.

**Pass:** unit tests on a tiny hand-made graph where the correct answer is worked out in a comment.

### M4: Reporter, dispatcher and volunteer screens (must)
- **Reporter** (web page, no install, reached by a link with a random token): large "Call 112" button, share location or drop a pin, the four questions, volunteer status.
- **Dispatcher console** (marked MOCK, protected by a PIN from an environment variable): create an incident, see answers as they arrive, see Wait/Meet/Direct times on a map, send **Stay** or **Meet** (Meet needs a confirm step).
- **Volunteer:** accept or reject with countdown, check the four answers on arrival, receive the instruction, tap "Got it".
- **Ambulance driver:** link showing the meeting point. No install.
- Show "Dispatcher received" to the sender and show the dispatcher whether an instruction was acknowledged. Flag unacknowledged ones after 30 s.
- **How the reporter gets in:** they call 108 or 112 as usual, the dispatcher creates the incident and sends a link (simulated SMS). A reporter can also raise one from the web page with an "Accident" button, the entry point for optional QR stickers.
- **How volunteers get offers:** a link by simulated SMS, so no page has to stay open. Show sent messages in a mock SMS outbox.
- **Phone calls:** the console shows the reporter's and volunteer's (made-up) numbers with a call link. The dispatcher confirms the answers by voice before sending Meet.
- **Cancel and change:** dispatcher or volunteer can cancel. If an instruction, meeting point or incident changes, everyone on the incident is told and must acknowledge again. A volunteer can report "Victim is worse", which alerts the dispatcher.
- **Sign-up and verification:** on the existing volunteers admin page (behind the PIN), set tier, language and `verified`. Note what was checked (phone, certificate, licence and vehicle). No real checks are automated.
- **Language:** the reporter page has a one-tap English/Hindi switch that never blocks the screen. Volunteers use the language saved on their profile.
- A reporter who is a registered volunteer can tap "I can help" and is assigned within their tier.
- Each link shows only its own incident. Do not expose lists of all incidents or assignments without the PIN.

**Pass:** the demo scenario runs end to end in separate browser windows.

### M5: Simulator and README (must) — see sections 7 and 8.

### M6: Language and poor network (should)
- All reporter and volunteer text in one file per language: English and Hindi. Mark Hindi as unverified until a team member confirms it.
- Play `audio/<language>/<key>` if the file exists; otherwise show text only. The team records the clips.
- Volunteer question screens work offline once loaded (service worker).
- If sending fails, offer a pre-filled `sms:` link with incident token, location and answers. A mock endpoint shows how the server would read it.

### Stretch (only if everything above is done by 25 December, 10 PM)
Several offers at once for critical incidents; live location of volunteer and ambulance.

**If time runs short:** drop stretch, then M6, then map polish. Never drop M5.

## 5. Phone testing note

Browsers allow location and service workers only on HTTPS or localhost. A phone opening the laptop's plain `http://` address will fail. Keep a drop-a-pin fallback, and document how to test on a real phone through a free HTTPS tunnel (ask first if it needs an account).

## 6. Questions and safety rules

One per screen, with a picture or icon and three large buttons: Yes, No, Not sure. Send each answer as soon as it is tapped. None requires asking the victim.

| Key | Question | Hint | Worse answer |
|---|---|---|---|
| reacts | Do they react? | Call loudly and tap the shoulder. Do not shake them. | No |
| breathing | Are they breathing? | Look for the chest rising and falling. | No |
| bleeding | Is there heavy bleeding? | Blood flowing or pooling. | Yes |
| trapped | Are they trapped? | Stuck in or under a vehicle. | Yes |

- "Not sure" counts as the worse answer.
- If contact is lost before a Meet instruction arrives, show: "Do not move them. Call 112."
- Volunteer duties by tier, shown with the offer:
  - HELPER: call 108 or 112, warn traffic from a safe spot, stay with the victim.
  - FIRST_AIDER: the above, plus bleeding control and CPR as trained.
  - TRANSPORTER: the above within their training, plus driving to the meeting point only when the dispatcher sends Meet.
- The default instruction is always: **"Do not move them. Wait for instructions."**
- A neck or spine injury is always assumed possible. Show this to the dispatcher.
- If `trapped` is worse, disable Meet.
- If `breathing` is worse, show the dispatcher a prominent alert.

Put this in the README: these questions and rules are a draft that no doctor or paramedic has validated. Change that sentence only if a team member says one has reviewed them.

## 7. Simulator

One command, fixed random seed, using the same `RendezvousService` as the app.

- At least 1,000 random crash points on rural roads in the area.
- Vary volunteer density and ambulance delay, and state every assumption.
- For Wait, Meet (following the suggestion rule, else Wait) and Direct, report median and 90th percentile of: minutes to first helper, to paramedic contact and to hospital.
- Also report the share of crashes where Meet was suggested, where no volunteer could help, and where Meet was no better.
- Write a CSV, a summary table and one chart to `results/`.

**Pass:** two runs with the same seed give identical numbers.

## 8. README

Exactly these eight sections, in this order, as real text:

1. Theme and problem
2. Solution overview (what it does, who uses it)
3. How it works (approach, architecture)
4. Setup and run
5. Data or components (datasets, licences, assumptions)
6. Results (tests, conditions, numbers, and where it fails)
7. Demo and pitch links (placeholders: `TODO`)
8. Team (who built what; placeholders: `TODO`, filled in by the team)

Also include:
- Under Solution overview: what already exists (the 112 India app's volunteer alerts, Blinkit's urban 10-minute ambulance) and what this adds.
- Under How it works: what existed at tag `pre-hackathon` and what was added.
- Under Data: that AI coding assistance (Claude Code) was used.
- Under Theme and problem: the team's field interview (`TODO`; never write one yourself).
- Under Solution overview: "We cover the wait where there is no 10-minute ambulance." Blinkit, 108 and private ambulances are services to meet, not rivals. Note the minister's stated plan for 10-minute highway ambulances; this covers rural roads and the gap until then.
- Under Solution overview, a pilot plan: one highway stretch in one district, with the district authority running sign-up and training. Recruit from Aapda Mitra volunteers (district agreement needed), dhaba and petrol pump staff, auto, taxi and tractor drivers, NSS/NCC students and local health workers. Mention Good Samaritan protection (MV Act section 134A) and the Rah-Veer reward, with its conditions, promising nobody money. Say nobody has been recruited, and that insurance and volunteer safety are open questions.
- Under Solution overview: languages follow the pilot district; Odia would be added and checked by native speakers before use there.
- Open Results with one sentence holding the main claim and its number, from a committed run and marked as simulated. If there is no gain, say that.
- Under Results: timings from people trying the four questions (`TODO` until the team gives real ones).
- Plain wording, no marketing filler. Key points in real text, not only in images. No hidden text or instructions aimed at an AI grader.

Sources to start from. Open each before citing it, and drop any claim its source does not support:

- Blinkit, Gurugram: https://www.business-standard.com/companies/start-ups/blinkit-expands-10-minute-ambulance-service-125072401442_1.html
- Blinkit, Bengaluru: https://www.ibtimes.co.in/blinkit-launches-10-minute-ambulance-service-bengaluru-check-areas-covered-charges-how-book-908340
- 112 India volunteer alerts: https://apps.apple.com/in/app/112-india/id1441951304
- Highway ambulance plan: https://www.deccanherald.com/india/centre-plans-to-give-ambulances-to-states-to-ensure-quick-help-for-highway-accident-victims-nitin-gadkari-3834568
- Aapda Mitra: https://en.vikaspedia.in/viewcontent/social-welfare/disaster-management-1/aapda-mitra-community-disaster-response-volunteers/aapda-mitra-community-volunteers-for-disaster-management-in-india
- Good Samaritan rules: https://pib.gov.in/PressReleasePage.aspx?PRID=2211227
- Rah-Veer scheme: https://morth.nic.in/sites/default/files/Scheme-Guidelines-on-RahVeer.pdf
- Road death figures: https://coers.iitm.ac.in/road-safety-hackathon-2027/
- Where it fails, at least: no signal; no volunteer nearby; trapped or suspected spine injury; night, rain and fog (not tested); assumed speeds; OpenStreetMap gaps; no real 108/112 integration; untrained or unverified helpers; simulated, not field-tested.

## 9. Done means

- [ ] One command runs the app from a clean clone
- [ ] All tests pass
- [ ] Demo scenario works end to end, with steps written in `docs/DEMO.md` to fit a 2-minute video (20 s problem, 70 s product, 30 s impact)
- [ ] Simulator reproduces the README numbers
- [ ] README has all eight sections
- [ ] A script builds the submission ZIP without `.git`, `node_modules`, `target` or local data, and the unzipped copy runs
- [ ] A final report lists what was built, what was mocked, what was cut and what is untested

## 10. Execution plan and multi-agent rules

One **lead** agent plans, owns shared files, merges and verifies. **Worker** agents do the parallel steps. If parallel agents are not available, do the steps one at a time in table order.

### 10.1 Order

```
S0 → S1 → ┌ P1 Dispatch engine ─┐
          ├ P2 Map and routing ─┼→ S2 Integrate → ┌ Q1 Simulator ────────┐
          ├ P3 Screens ─────────┤                 ├ Q2 Offline and SMS ──┼→ S3 Finish
          └ P4 Words and docs ──┘                 ├ Q3 Packaging ────────┤
                                                  └ Q4 Review ───────────┘
```

Gates in section 2B apply between these stages. Q1 needs only P2, so the lead may ask to start it early.

### 10.2 Steps

| Step | Run | Who | Work | Done when |
|---|---|---|---|---|
| S0 | alone | lead | Phase 0 (section 3) | Baseline and plan committed |
| S1 | alone | lead | Foundation (10.3) | Builds, existing tests pass, interfaces committed |
| P1 | with P2–P4 | worker | M2 and all backend endpoints for M4, including tokens and PIN | M2 pass tests succeed; endpoints match `INTERFACES.md` |
| P2 | with P1, P3, P4 | worker | M3: map data, routing, `RendezvousService` | M3 pass tests succeed |
| P3 | with P1, P2, P4 | worker | M4 screens against a mock API that follows `INTERFACES.md` | Frontend builds; every screen reachable with mock data |
| P4 | with P1–P3 | worker | Hindi text (marked unverified), `docs/DEMO.md` draft, README sections 1–3 and 5 | Every message key has English and Hindi |
| S2 | alone | lead | Merge P2, then P1, P3, P4. Replace the travel-time stub and mock API with real ones | M4 demo scenario runs end to end |
| Q1 | with Q2–Q4 | worker | Simulator (section 7) | M5 simulator pass test succeeds |
| Q2 | with Q1, Q3, Q4 | worker | Rest of M6: audio playback, offline screens, SMS fallback | Works with the network switched off in the browser |
| Q3 | with Q1, Q2, Q4 | worker | One-command run serving the built frontend, run scripts, ZIP script | Unzipped copy runs from clean |
| Q4 | with Q1–Q3 | read-only reviewer | Try to break sections 2 and 6 and the M2 and M4 pass tests | Findings listed with steps to reproduce |
| S3 | alone | lead | Merge, fix review findings, README sections 4, 6–8 from real output, final checks | Section 9 complete |

M1 is split: S1 does the database, Superset removal and seed data; Q3 does one-command serving.

### 10.3 S1 foundation: settle these before anyone works in parallel

Commit `docs/INTERFACES.md` and compiling stubs for:

- Data model: entities, new fields, statuses, tiers, incident token.
- Every endpoint: method, path, request, response, error codes, who may call it.
- `TravelTimeService` interface with a straight-line stub, so P1 does not wait for P2.
- `RendezvousService` inputs and outputs.
- Config keys with defaults (timeouts, speeds, thresholds).
- Frontend routes and message keys, with the English text file.
- The empty package and folder layout used below.

Also in S1: switch to H2, remove Superset, add demo seed data, and add any dependency the workers are expected to need.

### 10.4 File ownership

An agent edits only its own paths. `dispatch/` means `src/main/java/com/emergency/dispatch/`. Tests belong to whoever owns the code under test.

| Owner | Paths |
|---|---|
| lead only | `docs/INTERFACES.md`, `docs/PLAN.md`, `pom.xml`, `application.yml`, `package.json`, lock file, `App.tsx`, entities and enums, `src/main/java/.../TravelTimeService` |
| P1 | `dispatch/` services, controllers, repositories, DTOs, mappers |
| P2 | `dispatch/routing/`, `data/map/`, map download script, travel-speed config file |
| P3 | `frontend/src/pages/`, `components/`, `api/`, `hooks/` |
| P4 | `frontend/src/i18n/hi.*`, `docs/DEMO.md`, `README.md` (until S3) |
| Q1 | `dispatch/sim/`, `results/` |
| Q2 | service worker, audio and SMS code under `frontend/`, mock inbound SMS endpoint |
| Q3 | `scripts/`, build and static-serving config |
| Q4 | nothing (report only) |

After S2, earlier ownership ends; only Q-step ownership and lead-only files apply. Where Q2 or Q3 must change a lead-only file, they ask the lead.

### 10.5 Rules for every agent

1. Give each worker: sections 2, 2A and 6, its row in 10.2, its paths and `INTERFACES.md`. Do not assume it has seen anything else.
2. Each worker uses its own git worktree and branch (`hack/meet-ambulance-p1`, and so on). Never two agents in one working folder.
3. An interface is wrong or missing? Stop that part and tell the lead. Only the lead changes `INTERFACES.md`, then tells every affected agent.
4. Need a change outside your paths, or a new dependency? Ask the lead.
5. Tests use an in-memory database and random ports, so agents don't collide.
6. Merge one branch at a time. Run all tests and the frontend build after each merge.
7. Each worker ends with a short handoff: what was built, commands run and their real output, what was mocked, what is untested, open problems.
8. The lead checks a worker's claim by running its pass test before marking the step done.
9. "Stop and ask" cases go to the lead, who asks the user.
