# Baseline

State of the app before any hackathon work, measured on 25 December 2026.

- Code measured: tag `pre-hackathon` (`01c03ad`). The only commits after it at that time changed `CONTRACT.md`.
- Machine: Windows 11, Java 24.0.2 (default) and Java 21.0.7, Node 22.15.1, npm 10.9.2.

## Results

| Check | Command | Result |
|---|---|---|
| Backend tests, Java 24 | `mvnw.cmd clean test` | 23 run, 0 failed |
| Backend tests, Java 21 | `mvnw.cmd test` in a separate clone, with the wrapper jar copied in by hand | 23 run, 0 failed |
| Backend tests, fresh clone | `mvnw.cmd test` | **Failed to start**: `maven-wrapper.jar` is missing (see below) |
| Frontend install | `npm ci` | First try **failed**: a file error in this machine's npm cache. Passed with an empty cache folder (`npm ci --cache <new folder>`) |
| Frontend build | `npm run build` | Passed. One JavaScript file of 517 kB (161 kB compressed), with a size warning |
| Frontend lint | `npm run lint` | Passed with 2 warnings, both in `StatusBadge.tsx` |

Tests by class: `HelpRequestControllerTest` 6, `DispatchServiceTest` 7, `HelpRequestServiceTest` 4, `HubServiceTest` 4, `HaversineUtilTest` 2.

**Not checked:** the running app. It needs a PostgreSQL database with a real password in `application.yml`. There are no frontend tests, and no backend test uses a real database.

## Known gaps, checked in the code

| Gap | Confirmed? | Evidence |
|---|---|---|
| Unanswered offers never expire | Yes | `AssignmentStatus` has no expired state, and no scheduled job exists |
| Urgency does not affect dispatch | Yes | Urgency is only copied into responses (`AssignmentMapper`, `HelpRequestMapper`) |
| Unassigned requests are never retried | Yes | `offerToNextVolunteer` runs only when a request is created or an offer is rejected |
| Volunteers have no location | Yes | `Volunteer` has only a hub. `DispatchService` ranks hubs by straight-line distance, then volunteers by id |
| No access control | Yes | No login or security library. Every endpoint is open, and cross-site calls are allowed from anywhere (`WebConfig`) |

## Other problems found

1. **A fresh clone cannot build the backend.** `.gitignore` allows `maven-wrapper.jar`, but a later `*.jar` line blocks it again, so it was never committed. There is also no `mvnw` script for Mac or Linux.
2. **The `superset/` line in `.gitignore` does nothing.** It was saved in a different text encoding (UTF-16) from the rest of the file.
3. **Two accepts at once are not guarded.** `AssignmentService.accept` checks and then saves, with no database lock or version check.
4. **The reporter's page stops updating too early.** `RequestStatusPage` stops checking once a request is `UNASSIGNED`, so it would never show a volunteer found later.
5. **Anyone can act as any volunteer.** The volunteer page lists everyone and lets the visitor choose a name.
6. **Maps need the internet.** Map images come from openstreetmap.org and marker icons from unpkg.com.
7. **Default Superset login in the repository.** `application.yml`, `SupersetProperties.java` and `README.md` contain `admin`/`admin`. They go when Superset is removed, but stay in git history.
8. **npm reports known vulnerabilities in dependencies.** `npm ci` counted 11 (1 critical) and `npm audit` counted 20 (1 critical). Not investigated yet.
