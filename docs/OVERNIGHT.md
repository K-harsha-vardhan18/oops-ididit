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

