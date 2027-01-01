# Interfaces

What each part of the app promises the others. Only the lead changes this file. If something here is wrong or missing, stop that part and tell the lead.

The Java records in `dto/incident/` and `routing/`, and the TypeScript types in `frontend/src/types/incident.ts`, are the exact field lists. This file explains what they mean and who may use them.

## 1. Words

| Word | Meaning | In code |
|---|---|---|
| Incident | One crash | `HelpRequest` |
| Offer | One volunteer being asked to help with one incident | `Assignment` |
| Notice | Something everyone on an incident must read and acknowledge | `IncidentNotice` |
| Party | Reporter, volunteer or ambulance | `PartyRole` |
| Node | A road junction in the map data | `MeetingPoint.nodeId` |

## 2. Data model

**Volunteer**: added `latitude`, `longitude`, `tier`, `verified`, `language`, and what a person checked by hand (`phoneChecked`, `certificateChecked`, `licenceChecked`, `vehicleChecked`). A volunteer with no position never gets an offer.

**HelpRequest** (incident): `latitude`, `longitude` and `hub` may be empty until a location is shared. Added `reporterToken`, `ambulanceToken`, `source`, `reporterPhone`, `reporterLanguage`, `ambulanceBaseId`, `nearestRoundSince`, `driverRoundSince`, `noVolunteerSince`, `victimWorseAt`, `victimWorseSeenAt`, `closedAt`, `cancelReason`. New incidents use `requestType` MEDICAL and `urgency` CRITICAL.

| Incident status | Meaning |
|---|---|
| `CREATED` | Waiting for a location, or an offer is waiting for an answer |
| `UNASSIGNED` | Nobody has accepted and no offer is waiting. See "Asking again" in section 3 |
| `ASSIGNED` | At least one volunteer accepted, even while the other search continues |
| `COMPLETED`, `CANCELLED` | Closed. Nothing more can change |

**Assignment** (offer): added `token`, `expiresAt`, `acceptedAt`, `arrivedAt`, `closedAt`, `selfRequested`, and `forNearest` and `forDriver`: the searches it counts for (section 3).

| Offer status | Meaning |
|---|---|
| `ASSIGNED` | Offered, waiting for an answer |
| `ACCEPTED` | The volunteer is helping |
| `REJECTED`, `EXPIRED`, `CANCELLED`, `COMPLETED` | Closed |

**IncidentAnswer**: one row per tap, never changed. A volunteer's answer also stores their offer. **IncidentNotice** and **NoticeAck**: see section 5. Each volunteer has their own `NoticeAck`. **MockSms**: simulated messages.

`HelpRequest`, `Assignment` and `Volunteer` have a `version` column, so two conflicting saves cannot both succeed.

Tokens are 22 characters holding 128 random bits (`Tokens.newToken()`).

## 3. Dispatch rules (P1)

Each incident has two searches, which run side by side:

| Search | Who is asked, in order of driving time |
|---|---|
| `NEAREST` | Every candidate, of any type. Once a driver has accepted, only people who would arrive sooner than that driver |
| `DRIVER` | Only transporters who would reach the crash before the ambulance |

1. The searches start when the incident has a location.
2. Candidates: `verified`, status `AVAILABLE`, has a position, no waiting or accepted offer, and not already asked about this incident. Hub and speciality are ignored.
3. Volunteer arrival = `volunteerResponseDelay` + drive. Ambulance arrival = `dispatchDelay` + drive. Someone without a known road to the crash comes last in `NEAREST` and is never asked by `DRIVER`.
4. Each search has at most one waiting offer and at most one accepted volunteer. `expiresAt` = now + `dispatch.offer-timeout`.
5. A job runs every `dispatch.offer-check-interval`, marks late offers `EXPIRED` and offers to the next volunteer. Accepting also compares the time itself, so a late accept fails even if the job has not run.
6. Accepting locks the incident row first. Two people can accept at the same moment for different searches. In one search exactly one succeeds; the other gets 409.
7. If nobody has accepted and neither search has a waiting offer or anyone to ask, the incident becomes `UNASSIGNED`.
8. When a volunteer becomes available (finished, cancelled, or edited or created by an admin), search again for every incident with an open search: first those where nobody has accepted, then the others, each oldest first. That volunteer may be asked straight away, even if an earlier offer to them `EXPIRED`. Everyone else follows "Asking again".
9. If a volunteer cancels, their offer becomes `CANCELLED`, only the searches they filled restart, the other volunteer stays, and everyone gets a `notice.volunteerChanged` notice with instruction `STAY`.
10. The ambulance base is the one with the shortest driving time to the crash. Choosing it never waits for a volunteer.
11. Use the shared `Clock` bean, never `Instant.now()`, in services.

### Two searches

1. If the same person is next in both searches, they get one offer that counts for both (`forNearest` and `forDriver`). Nobody ever has two offers for one incident at the same time: someone with a waiting offer is not a candidate for the other search.
2. If someone accepts for `NEAREST`, there is no driver yet, and they would reach the crash before the ambulance as a transporter, they fill both searches. A waiting `DRIVER` offer becomes `CANCELLED`. The same check runs when a volunteer leaves or the location changes, so an accepted transporter is never overlooked.
3. If a driver accepts first, a waiting `NEAREST` offer to someone who would not arrive sooner becomes `CANCELLED`. An offer from "I can help" stays, because that person may already be there.
4. "I can help" replaces only a waiting `NEAREST` offer, and does nothing if that search is filled. If the waiting offer counted for both, it stays as a `DRIVER` offer.
5. If the location changes, a waiting `DRIVER` offer to someone who no longer beats the ambulance becomes `CANCELLED`.

**Locks:** first the incident, then at most one volunteer. Each search runs in its own transaction, so two volunteers are never locked together while asking. If the chosen volunteer was taken meanwhile, the search starts again in a new transaction. One exception: closing an incident frees both of its volunteers at once. That cannot deadlock, because nobody else who holds a volunteer waits for a second one.

### Asking again

These rules apply to each search on its own. A turn counts for the person, whichever search asked them.

1. When a search has nobody left to ask, wait `dispatch.retry-after` after its last offer closed. Then a new round starts: everyone whose offer `EXPIRED` gets one more turn, one after the other, in the order of that search. Within a round there is no extra wait.
2. A volunteer who rejected an offer or left the incident is never asked about it again.
3. One volunteer gets at most `dispatch.max-asks` offers per incident, both searches together. Offers withdrawn by the app count too. "I can help" still works once after that, because then the volunteer is asking.
4. If a volunteer leaves, that closes an offer. People who have not had their turn in the current round are asked straight away; the others after the wait in rule 1.
5. A search stops when it is filled or the incident is closed.

`noVolunteerAlert` is true from the moment every candidate has been asked at least once and nobody has accepted, also if there was nobody to ask at all. It stays on while people are asked again, and clears when someone accepts. If the last accepted volunteer leaves and everyone was asked before, it comes back at once.

`noDriverFound` is true if someone has accepted, nobody who accepted is a transporter, and no `DRIVER` offer is waiting. The console shows it as plain text, not as an alert.

## 4. Answers and safety rules (P1 enforces, P3 shows)

- `worse`: REACTS or BREATHING answered `NO`; BLEEDING or TRAPPED answered `YES`; any `NOT_SURE`.
- For each question, take each volunteer's newest answer. If they differ, the worse one counts; if they are equally bad, the newest. If no volunteer has answered, it is the reporter's newest one.
- The answers of a volunteer who has left are ignored only if a current volunteer has answered the same question.
- `breathingAlert` is true when the breathing answer that counts is worse.
- `reporterWorseAlert` is true when a volunteer's better answer counts, but the reporter has given a worse one after it. It only tells the dispatcher: it does not change which answer counts.
- `spineInjuryAssumed` is always true.
- "Dispatcher received" is shown only after the console has reported the answer as seen (`POST /seen`), not merely when the server saved it.

**The driver** is the accepted volunteer with `forDriver`. If there is none, it is an accepted transporter who would arrive after the ambulance: Meet is then not suggested, but the dispatcher may still send it. Sending Meet sets `forDriver`, so nobody who accepts later can become the driver instead. `meetDriver` in `IncidentDetail` is the person who would be told to drive.

`meetBlockers` (any one disables Meet, and the server refuses it) look at the driver only. The other volunteer never counts, except that their trapped answer can be the worse one:

| Blocker | When |
|---|---|
| `INCIDENT_CLOSED` | The incident is completed or cancelled |
| `NO_VOLUNTEER` | No accepted offer |
| `NOT_VERIFIED` | An admin has withdrawn the driver's verification since they accepted |
| `NOT_TRANSPORTER` | Nobody who accepted is a transporter |
| `VOLUNTEER_NOT_ARRIVED` | The driver has not tapped "I have arrived", or the location was set or changed since |
| `TRAPPED` | The trapped answer that counts is worse |
| `TRAPPED_NOT_ANSWERED` | The driver has not answered the trapped question themselves since they arrived |
| `NO_MEETING_POINT` | The calculation found no meeting point |

If Meet is not *suggested* but not *blocked*, the dispatcher may still send it. The console must show that it is not suggested, and why.

## 5. Notices and acknowledgements

- Creating an incident creates the first notice: `INSTRUCTION`, `STAY`, `notice.stay`.
- A new notice replaces the old one, and every party must acknowledge again. The newest notice's `instruction` is the current one.
- A party must acknowledge only if it is on the incident: the reporter and ambulance always, each volunteer after accepting. Each volunteer acknowledges separately, and `AckView` holds their name for the console.
- A volunteer who accepts later must acknowledge the current notice. Their 30 seconds start at `acceptedAt`.
- `overdue`: not acknowledged within `dispatch.ack-timeout`. The first `STAY` notice is never overdue for the reporter or ambulance, because nobody may have opened the link yet.
- Acknowledging an older notice returns 409 `NOTICE_OUTDATED`. So does sending Meet with the `noticeId` of an older notice: another dispatcher may have sent something meanwhile.
- A volunteer who was helping when the incident was cancelled still sees that notice and must acknowledge it.

| Event | Kind | Instruction | `messageKey` |
|---|---|---|---|
| Incident created, or dispatcher sends Stay | `INSTRUCTION` | `STAY` | `notice.stay` |
| Dispatcher sends Meet | `INSTRUCTION` | `MEET` | `notice.meet` |
| Location changed, or set for the first time after a volunteer accepted | `INCIDENT_CHANGED` | `STAY` | `notice.locationChanged` |
| Volunteer cancelled | `INCIDENT_CHANGED` | `STAY` | `notice.volunteerChanged` |
| Incident cancelled | `CANCELLED` | `STAY` | `notice.cancelled` |

A changed location or volunteer always goes back to `STAY`. The app never sends `MEET` by itself. If any blocker appears after `MEET`, for example a worse trapped answer, `meetProblemAlert` is true: the console shows a red alert and the dispatcher decides.

Pages choose the wording for their own party: for `notice.meet` the reporter page shows `notice.meet.reporter` and the ambulance page `notice.meet.ambulance`; for `notice.stay` the ambulance page shows `notice.stay.ambulance`.

Only the driver is told to drive. For the other volunteer, the server replaces `notice.meet` with `notice.meet.other` and leaves out the meeting point and the route. Their page also hides "Victim handed over" and the duties, because a transporter's duties mention driving to the meeting point.

## 6. Endpoints

All paths start with `/api`. Bodies are JSON. Pages ask again every 2 seconds.

Access: **open** = anyone; **token** = whoever has the link; **PIN** = header `X-Dispatcher-Pin`.

### Open

| Method and path | Request | Response |
|---|---|---|
| `POST /public/incidents` | `RaiseIncidentRequest` | 201 `IncidentLink` |
| `GET /public/map` | – | `RoadMap` |

### Reporter (token in the path)

| Method and path | Request | Response |
|---|---|---|
| `GET /reporter/{token}` | – | `ReporterView` |
| `PUT /reporter/{token}/location` | `LocationRequest` | `ReporterView` |
| `PUT /reporter/{token}/language` | `LanguageRequest` | `ReporterView` |
| `POST /reporter/{token}/answers` | `AnswerRequest` | `ReporterView` |
| `POST /reporter/{token}/acks` | `AckRequest` | `ReporterView` |
| `POST /reporter/{token}/help` | `HelpOfferRequest` | 202, no body |

`/help` ("I can help") always returns 202 and never says whether the number is registered. Someone who measures response times or watches the search could still guess it. It works once per volunteer and incident. If the number belongs to a verified, available volunteer and the `NEAREST` search is not filled, its waiting offer is replaced and that volunteer gets an offer (`selfRequested`) by simulated SMS. Opening that link and accepting proves they hold the phone. Their tier still applies.

### Volunteer (offer token in the path)

| Method and path | Request | Response |
|---|---|---|
| `GET /volunteer/{token}` | – | `VolunteerView` |
| `POST /volunteer/{token}/accept` | – | `VolunteerView` |
| `POST /volunteer/{token}/reject` | – | `VolunteerView` |
| `POST /volunteer/{token}/arrived` | – | `VolunteerView` |
| `POST /volunteer/{token}/answers` | `AnswerRequest` | `VolunteerView` |
| `POST /volunteer/{token}/worse` | – | `VolunteerView` |
| `POST /volunteer/{token}/acks` | `AckRequest` | `VolunteerView` |
| `POST /volunteer/{token}/cancel` | `CancelRequest` | `VolunteerView` |
| `POST /volunteer/{token}/complete` | – | `VolunteerView` |

Before accepting, the volunteer sees the driving time but not the exact place. `answers` holds the answers that count, and `ownAnswers` this volunteer's own newest ones. After Meet is sent, `/complete` works only for the driver. After an offer closes, the page shows only its status: no location or answers. The one exception is the notice described in section 5.

### Ambulance (token in the path)

| Method and path | Request | Response |
|---|---|---|
| `GET /ambulance/{token}` | – | `AmbulanceView` |
| `POST /ambulance/{token}/acks` | `AckRequest` | `AmbulanceView` |

### Dispatcher (PIN)

| Method and path | Request | Response |
|---|---|---|
| `GET /dispatcher/session` | – | 204 if the PIN is right |
| `GET /dispatcher/incidents` | – | `IncidentSummary[]`, newest first |
| `POST /dispatcher/incidents` | `RaiseIncidentRequest` | 201 `IncidentDetail`; also "sends" the reporter link by simulated SMS if a phone number is given |
| `GET /dispatcher/incidents/{id}` | – | `IncidentDetail` |
| `PUT /dispatcher/incidents/{id}/location` | `LocationRequest` | `IncidentDetail` |
| `POST /dispatcher/incidents/{id}/seen` | `SeenRequest` | `IncidentDetail` |
| `GET /dispatcher/incidents/{id}/options` | – | `OptionsView` |
| `POST /dispatcher/incidents/{id}/instructions` | `InstructionRequest` | `IncidentDetail` |
| `POST /dispatcher/incidents/{id}/cancel` | `CancelRequest` | `IncidentDetail` |
| `POST /dispatcher/incidents/{id}/complete` | – | `IncidentDetail` |
| `GET /dispatcher/sms` | – | `SmsView[]`, newest first |

`/options` uses the driver. If there is none, it uses the volunteer with the waiting `DRIVER` offer, then any accepted volunteer, then any waiting offer, or none.

`IncidentDetail` holds the waiting or accepted offer of each search as `nearest` and `driver`. It can be the same offer.

### Existing endpoints (PIN)

Everything under `/requests`, `/assignments`, `/volunteers` and `/hubs` keeps its current behaviour but now needs the PIN, including single items, because their numbers are easy to guess.

### Text messages from the phone (Q2, MOCK)

If an answer cannot be sent, the reporter and volunteer pages offer an `sms:` link with a pre-filled message. No real number receives it: the link uses the made-up number `0000000112`.

```
MTA1 <token> <latitude>,<longitude> R=Y B=N H=? T=N
```

- `MTA1` is the format's name and version. The token is the reporter's or volunteer's own link token.
- The location is `-` if unknown. R, B, H and T are reacts, breathing, heavy bleeding and trapped. `Y`, `N` and `?` are yes, no and not sure. Leave out questions that have no answer.

| Method and path | Who | Body | Reply |
|---|---|---|---|
| POST `/api/mock/sms/inbound` | dispatcher (PIN) | `{ "from": "0000000099", "body": "MTA1 ..." }` | 200 with what was understood: `{ party, location, answers }` |

- It shows how a server connected to a real SMS service would read the message. The console's text message page has a form for it, labelled MOCK.
- Answers and location go through the same services as the web pages, so the same rules apply. A reporter's message sets the location only if none is known yet, because it may be older than a correction. A volunteer's message never does.
- The message is stored in the outbox with direction `INBOUND`, without the token in any log.
- 400 `SMS_NOT_UNDERSTOOD` if the format is wrong, 404 `LINK_NOT_FOUND` for an unknown token.

## 7. Errors

`ErrorResponse`: `timestamp`, `status`, `error`, `message`, `path`, `code`, `violations`. In Java: `new BusinessException(message, HttpStatus, code)`.

| Status | `code` | When |
|---|---|---|
| 400 | – | Invalid request |
| 400 | `CONFIRMATION_REQUIRED` | Meet without `confirmed` and `answersConfirmedByVoice` |
| 401 | `PIN_REQUIRED` | PIN missing or wrong |
| 404 | `LINK_NOT_FOUND` | Unknown token |
| 409 | `OFFER_EXPIRED` | Accepting after `expiresAt` |
| 409 | `OFFER_TAKEN` | Another volunteer has accepted for the same search |
| 409 | `NOT_THE_DRIVER` | Completing after Meet was sent, by the volunteer who is not driving |
| 409 | `OFFER_CLOSED` | The offer was rejected, cancelled or completed, or the action needs an accepted offer |
| 409 | `INCIDENT_CLOSED` | The incident is completed or cancelled |
| 409 | `MEET_BLOCKED` | Any `meetBlockers` value applies |
| 409 | `NO_LOCATION` | Options requested before a location is known |
| 409 | `NOTICE_OUTDATED` | Acknowledging an old notice |
| 400 | `SMS_NOT_UNDERSTOOD` | A simulated incoming message has the wrong format |

## 8. Java services

In `routing/`. The interfaces and records belong to the lead; P2 writes the implementations and deletes the three stubs.

- `TravelTimeService.route(from, to, vehicle)`: fastest route by road, or empty.
- `MapDataService.roadMap()`: roads for drawing, hospitals and ambulance bases.
- `RendezvousService.compare(input)`: Wait, Meet and Direct.

All times are minutes after the crash was reported. With delays from `CareTimings`:

- **Wait:** contact = `dispatchDelay` + ambulance drive to crash. Hospital = contact + `loading` + drive to hospital.
- **Meet:** volunteer ready to leave = `volunteerResponseDelay` + drive to crash + `decisionDelay` + `loading`. For each junction on the route between the crash and the ambulance's start: contact = the later of (ready + volunteer drive to it) and (`dispatchDelay` + ambulance drive to it). Choose the earliest contact. Hospital = contact + `transfer` + ambulance drive to hospital. The crash itself is not a meeting point.
- **Direct:** hospital = ready + volunteer drive to hospital. Contact equals hospital arrival.
- **First helper:** the volunteer's or ambulance's arrival at the crash, whichever is first. In Direct, the volunteer's.
- **Hospital:** the one that gives the earliest arrival for that option.

Meet is suggested only if all of these hold: the volunteer is a transporter; the volunteer reaches the crash before the ambulance would; contact is at least `minContactGain` minutes earlier than Wait; hospital arrival is not later than Wait. List every rule that fails in `reasons`.

Known limit: times are planned from the moment of the report. They are not updated with where the vehicles really are.

## 9. Settings

| Key in `application.yml` | Default | Environment variable |
|---|---|---|
| `dispatch.pin` | blank: random at startup, printed in the terminal | `DISPATCHER_PIN` |
| `dispatch.public-base-url` | `http://localhost:8080` | `PUBLIC_BASE_URL` |
| `dispatch.offer-timeout` | `30s` | – |
| `dispatch.offer-check-interval` | `1s` | – |
| `dispatch.retry-after` | `2m` | – |
| `dispatch.max-asks` | `3` | – |
| `dispatch.ack-timeout` | `30s` | – |
| `dispatch.demo-data.enabled` | `true` | – |
| `dispatch.timings.*` (minutes, assumptions) | dispatch 3, volunteer response 2, decision 2, loading 3, transfer 3, minimum gain 5 | – |

Road speeds are in `travel-speeds.yml` (P2). Test settings are in `src/test/resources/config/application.yml`: PIN `test-pin`, no demo data, and the expiry job effectively off.

## 10. Pages

| Route | Page | For |
|---|---|---|
| `/` | `HomePage` | Everyone |
| `/accident` | `AccidentPage` | Reporter, entry point for QR stickers |
| `/r/:token` | `ReporterPage` | Reporter |
| `/v/:token` | `VolunteerLinkPage` | Volunteer |
| `/a/:token` | `AmbulancePage` | Ambulance driver |
| `/dispatcher` | `IncidentListPage` | Dispatcher (MOCK, PIN) |
| `/dispatcher/incidents/:id` | `IncidentPage` | Dispatcher (MOCK, PIN) |
| `/dispatcher/sms` | `SmsOutboxPage` | Dispatcher (MOCK, PIN) |
| `/dispatcher/analytics` | `AnalyticsPage` | Dispatcher (MOCK, PIN). Made-up incidents that come with the page; it asks the server for nothing |
| `/admin/volunteers`, `/admin/hubs` | existing pages | Dispatcher (PIN) |

Old addresses: `/user/request` leads to `/accident`; every other unknown address leads to `/`.

- Text comes from `translate(language, key)` in `src/i18n`. Reporter, volunteer and ambulance pages contain no text of their own. Dispatcher and admin pages are English only and may contain text directly.
- `VITE_USE_MOCK_API=true` makes `src/api` answer from made-up data. Every file under `src/api/mock/` belongs to P3.
- If the server cannot be reached and there is no `MEET` instruction, the reporter and volunteer pages show `safety.contactLost`.
- The contract's mocks (dispatcher console, SMS, volunteers, ambulance positions) are labelled MOCK on screen.

## 11. Folders and owners

As in section 10.4 of `CONTRACT.md`, plus:

| Path | Owner |
|---|---|
| Interfaces and records in `dispatch/routing/` | lead |
| Implementations in `dispatch/routing/`, `travel-speeds.yml`, `data/map/` | P2 |
| `dispatch/config/` | lead; P1 may add the PIN check here |
| `dispatch/dto/incident/`, `frontend/src/types/`, `frontend/src/i18n/en.ts`, `frontend/src/i18n/index.ts` | lead |
| `frontend/src/i18n/hi.ts` | P4 |
| `frontend/src/api/mock/`, `frontend/src/utils/` | P3 |

`data/map/*.json` is available in Java as `classpath:map/`.

## 12. Simulator settings (Q1)

**Fixed on 25 December 2026 before the first run, so that nobody can choose them to suit the result.** All are assumptions, not measurements. If one must change, record the old value, the new value and the reason here.

| Setting | Value |
|---|---|
| Random seed | 2027 |
| Crash points | 2,000, spread evenly by road length over all mapped roads except `residential` |
| Volunteers in the area | low 25, **medium 75**, high 225, at random points on mapped roads |
| Tier of each volunteer | 50% helper, 25% first aider, 25% transporter |
| Chance that a volunteer accepts an offer | 50%. Each one who does not costs the 30-second offer time |
| Extra ambulance delay, added to `dispatch-delay` | **0**, 10 and 20 minutes |
| Everything else | `application.yml` and `travel-speeds.yml`, as in the app |

- **Main result:** the bold values, medium density and no extra delay. It was chosen in advance and is the one the README leads with, whatever it shows.
- The same crash points, volunteers and random draws are used for every option, so the comparison is fair.
- **Asking order, changed on 28 December 2026 before the new run.** Old: one volunteer at a time, first transporters who beat the ambulance, then everyone else, each by driving time. New: the two searches of section 3, side by side. Reason: the app now asks this way, and the simulator must copy the app. No other setting changed.
- Both orders run on the same crash points, volunteers and random draws. The old results stay in `results/one-at-a-time/`, next to the new ones.
- Both searches start together, and each unanswered offer costs 30 seconds in its own search only.
- With two volunteers, the times of Meet and Direct count the driver, as in the app. First help is whoever arrives first.
- Asking again is not simulated. A simulated volunteer's yes or no is fixed, so asking twice changes nothing.
- **Meet** follows the suggestion rule, else counts as Wait. **Direct** applies when a transporter accepted, else counts as Wait.
- **"No volunteer could help"** means nobody accepted, or everyone who accepted would arrive after the ambulance.
- **"Meet was no better"** means a transporter arrived before the ambulance, but the rule did not suggest Meet.

Checks on the main result, reported next to it:

1. NH55 can be crossed at every junction. The map has few crossings, which may make Wait look worse than it is.
2. All speeds 20% lower.
3. The share of suggested cases where the ambulance would have passed or missed the meeting point before the dispatcher decides. The calculation assumes it can head there from the start.
