# Build contract 2: ask two volunteers, and keep asking

For Claude Code, working in the `oops-ididit` repository. It builds on `hack/meet-ambulance` (checked at commit `0d4c8bc`).

## 1. Goal

1. **Two volunteers at once.** Ask the nearest volunteer and the nearest suitable driver at the same time.
2. **Keep asking.** If nobody accepts, ask again after a pause and alert the dispatcher.

**Why:** today every driver who can beat the ambulance is asked first, one by one. A first aider next door may wait behind a driver who is 15 minutes away. And once every offer has expired, nobody is asked again until some volunteer becomes free.

## 2. Rules

`CONTRACT.md` still applies: hard rules (section 2), gate reports (2B), and the four questions and safety texts (6). Three differences:

- Its deadline, code freeze and overnight exception no longer apply. Wait for approval at every gate.
- Work on a new branch, `feature/two-volunteers`, made from `hack/meet-ambulance`. If there are uncommitted changes, stop and ask. Do not change `main` or `hack/meet-ambulance`, and do not push unless asked.
- Work alone, one milestone at a time. The changes touch the same files, so parallel workers would collide.

**Not part of this job:** live positions, times that update as vehicles move, new ambulance bases, PIN limits, the analytics page, deleting old pages.

**Stop and ask** if a rule below cannot work as written, or if a safety rule would change in a way section 4 does not describe.

## 3. Asking volunteers

### Two searches

Each incident has two searches, which run side by side:

| Search | Who is asked, in order of driving time |
|---|---|
| `NEAREST` | Every candidate, of any type |
| `DRIVER` | Only transporters who would reach the crash before the ambulance |

"Candidate" keeps its meaning from section 3 of `docs/INTERFACES.md`.

1. Each search has at most one waiting offer, and each offer lasts 30 seconds as now.
2. At most two volunteers can be accepted, one per search.
3. A volunteer never has two offers for one incident at the same time. If the same person is next in both searches, send one offer that counts for both.
4. If a volunteer accepts a `NEAREST` offer and also qualifies as a driver, both searches are filled. Withdraw any waiting `DRIVER` offer as `CANCELLED`.
5. If a driver accepts first, continue `NEAREST` only with people who would arrive sooner than that driver.
6. If a volunteer leaves, restart only the searches they filled. The other volunteer stays.
7. "I can help" replaces only a waiting `NEAREST` offer. It does nothing if that search is already filled. If the person qualifies as a driver, rule 4 applies when they accept.
8. The incident is `ASSIGNED` as soon as one volunteer has accepted, even while the other search continues. It is `UNASSIGNED` only when nobody has accepted and no offer is waiting.

**Locking:** the engine locks the incident first, then at most one volunteer. Keep that order. Create the two offers in separate transactions, so that two volunteers are never locked together.

### Asking again

1. When a search has nobody left to ask, wait `dispatch.retry-after` (new setting, default 2 minutes) after its last offer closed. Then ask again those whose offer expired.
2. Never ask someone again who rejected the offer or left the incident.
3. Ask one person at most `dispatch.max-asks` times per incident (new setting, default 3).
4. A new or newly free volunteer is still asked straight away.
5. Stop when the search is filled or the incident is closed.
6. The dispatcher sees a red alert, `noVolunteerAlert`, from the moment everyone has been asked once and nobody has accepted. It clears when someone accepts. If a volunteer has accepted but there is no driver, show "No driver found" as plain text, not as an alert.

## 4. Safety with two volunteers

The user approves these rules by giving you this contract.

1. **Answers:** take each volunteer's newest answer. If the two differ, the **worse** one counts. "Not sure" is still a worse answer. With one volunteer, nothing changes. Leave out the answers of someone who has left only if a current volunteer has answered the same question.
2. **Meet** depends on the driver only. They must be accepted, verified, a transporter and arrived. The trapped question must have been answered by the driver after they arrived.
3. **Only the driver** is told to drive. The other volunteer's page says: "The other volunteer is driving the victim to the meeting point. You are not driving." Add it in English and Hindi, and mark the Hindi as unverified.
4. **Acknowledgements:** each volunteer taps "Got it" separately, and the dispatcher sees who has not.
5. **If either volunteer leaves,** everyone goes back to "Do not move them. Wait for instructions.", as now.
6. **After Meet is sent,** only the driver or the dispatcher can complete the incident. The other volunteer gets a 409.
7. The app still never sends Meet by itself.

## 5. Code that assumes one volunteer

Start here, then search for others.

| Place | What assumes one volunteer |
|---|---|
| `DispatchService` | `search`, `inAskingOrder`, `accept`, `offerToPhoneOwner`, `cancelByVolunteer`, `completeByVolunteer` |
| `HelpRequestRepository.findIdsWithoutActiveOffer` | Skips incidents that already have an offer or a volunteer |
| `DispatchTriggers.checkOffers` | Never asks an expired volunteer again |
| `MeetCheckService.check` | Takes the first active offer, which may not be the driver |
| `NoticeService` | One acknowledgement for "the volunteer", and one message sent |
| `AnswerService.current` | The newest volunteer answer wins, whoever gave it |
| `IncidentViewService` | `activeOffer` and `searchState` |
| Dispatcher pages | `PeoplePanel`, `DecisionPanel`, `MeetConfirm`, `types/incident.ts`, `api/mock/` |
| `sim/OfferRound` | Copies the old order |

The reporter page shows the volunteer who will arrive first. Before accepting, a volunteer still sees no exact place and nothing about the victim.

## 6. Milestones

Stop at the end of each one, report as in section 2B of `CONTRACT.md`, and ask "Shall I continue?"

### M1. Asking again

First run all existing tests and record the result. Then build "Asking again" with today's single search, including the alert.

**Done when tests show:** expired volunteers are asked again after 2 minutes and not before; those who rejected are not; the limit of 3 holds; the alert appears and clears; nothing is sent for a closed incident.

### M2. Two volunteers on the server

Update `docs/INTERFACES.md` first, then the code.

**Done when tests show:**

- Both offers go out together, and one offer is sent when the same person is next in both searches.
- Each case in section 3, rules 4 to 8.
- Two people accepting at the same moment works for different searches, and never puts two people in one search.
- Two incidents at the same moment never share a volunteer or deadlock.
- Every rule in section 4, including Meet being refused when only the non-driver has arrived.

### M3. Pages and demo

The dispatcher sees both volunteers, labelled "Nearest" and "Driver", each with status and acknowledgement. Update the mock API, the demo data and `docs/DEMO.md`.

**Done when:** you have clicked through the whole demo in a browser with both volunteer pages open, and the frontend build and lint pass.

### M4. Simulator and README

1. Before running, write the change and its reason in section 12 of `docs/INTERFACES.md`.
2. Run the old and new order on the same 2,000 crashes, seed and random draws. Change no other setting.
3. Report first helper (median and 90th percentile), the share of crashes where a driver arrives before the ambulance, how often two volunteers are used, and the Wait, Meet and Direct table.
4. Keep the old results next to the new ones. Update the README from the committed run, whatever it shows.

Asking again is not simulated: a simulated volunteer's yes or no is fixed, so asking twice changes nothing. Say so in the README.

**A rough check to compare with, not a result to quote:** a separate Python estimate for 75 volunteers gave a median first helper of about 9 minutes instead of about 11, and a 90th percentile of about 20 instead of about 26. The share with a driver arriving first stayed near 50%. If your numbers are far from these, look for a mistake in either one and report it. Do not adjust settings to match.

## 7. Done means

- All tests pass, old and new. If an old test had to change, the commit message says why.
- `scripts\run.cmd` starts the app from a clean clone, and the demo works from start to finish.
- A second simulator run gives identical files.
- The README describes the new behaviour, its limits and the new numbers.
- The final report lists what is mocked, untested or broken.
