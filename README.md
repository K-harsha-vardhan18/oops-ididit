# Meet the Ambulance

A proof of concept for the Road Safety Hackathon 2027. It is a prototype for a demo, not a real emergency service. In an emergency in India, call 112.

**Status, 25 December 2026:** the parts are still being joined together, and the simulator has not run. TODO (lead): update this line when both are done.

## 1. Theme and problem

**Theme 3: Emergency Care that Saves Crash Victims.**

After a crash on a rural road, the injured person waits while an ambulance drives out to them, and then travels to a hospital. If the ambulance starts far away, that wait can be long. Someone who lives or works nearby may be able to arrive first, but has no agreed way to help and no dispatcher telling them what to do.

- In 2024, rural areas had 70.8% of India's road deaths. National Highways had 36.6% of deaths on about 31% of accidents. [[1]](#sources)
- Crashes are becoming more deadly: 36.3 deaths per 100 accidents in 2024, up from 21.6 in 2005. [[1]](#sources)
- The Motor Vehicles Act calls the first hour after a serious injury the "golden hour", when quick medical care has the best chance of preventing death. [[2]](#sources)

**Who this is for:** people hurt on rural roads and highways where the ambulance has a long way to come.

**The claim we are testing:** a nearby volunteer can reach the victim before the ambulance and, when a dispatcher approves it, drive the victim to meet the ambulance on the way. This may shorten the time until a paramedic starts care. It is unproven. Section 6 will report what our simulator shows, including if there is no gain.

**Field interview:** TODO (team): who was interviewed, when, where, and what they said, with their permission.

## 2. Solution overview

### What it does

1. The person at the crash calls 108 or 112 as usual. The dispatcher creates an incident and sends them a web link. A person can also start from an "Accident" button on the web page.
2. The reporter shares the location and answers four questions: do they react, are they breathing, is there heavy bleeding, are they trapped.
3. The app offers the incident to one verified volunteer at a time, by road travel time. An unanswered offer passes to the next volunteer after 30 seconds.
4. The app compares three options: **Wait** for the ambulance, **Meet** it on the way, or drive **Direct** to hospital. Direct is only a comparison and is never an instruction.
5. The dispatcher decides. Everyone is told "Do not move them. Wait for instructions." unless the dispatcher confirms the answers by voice and sends Meet.

The normal ambulance response never waits for a volunteer.

### Who uses it

| Person | What they get |
|---|---|
| Reporter | A web link in English or Hindi, with a large "Call 112" button. Nothing to install |
| Volunteer | A link with an offer, their duties, the four questions and the current instruction |
| Dispatcher | A console with the answers, alerts, map and the three options |
| Ambulance driver | A link showing where to go |

### What is a mock

| Part | In this prototype |
|---|---|
| Dispatcher console | **Mock.** Not connected to 108, 112 or any control room |
| SMS | **Mock.** Messages appear in an on-screen outbox. None are sent |
| Volunteers | **Mock.** Made-up people and phone numbers. Nobody has been recruited |
| Ambulance bases and positions | **Mock.** Made up |

### Safety

**The four questions and the safety rules are a draft that no doctor or paramedic has validated.** They must be reviewed before anyone uses them for a real crash.

- The app never decides to move a victim. A dispatcher does.
- "Not sure" counts as the worse answer.
- If the victim is trapped, or nobody has answered that question, Meet is disabled.
- A neck or spine injury is always assumed possible, and the dispatcher is told so.
- If contact is lost before a Meet instruction arrives, the page shows: "Do not move them. Call 112."

### What already exists, and what this adds

**We cover the wait where there is no 10-minute ambulance.** Blinkit, 108 and private ambulances are services to meet, not rivals.

| Service | What its source says |
|---|---|
| 112 India app | People can register as volunteers, upload documents and, once approved, receive alerts about victims nearby. [[3]](#sources) |
| Blinkit ambulance, Gurugram | In July 2025 it had 12 ambulances and covered almost half the city. The company said they arrived within 10 minutes 83% of the time. [[4]](#sources) |
| Blinkit ambulance, Bengaluru | In November 2026 it launched with four ambulances in four areas of the city. [[5]](#sources) |
| Government plan for highways | In December 2025, minister Nitin Gadkari said the Centre plans to give ambulances to states, on condition that they reach accident spots within 10 minutes. [[6]](#sources) |

The highway plan could shorten the wait on the roads it covers. Our idea is for rural roads outside it, and for the time until it is in place.

What this prototype adds is one shared picture for four people. It combines a volunteer's road travel time with the ambulance's, works out where they could meet, and leaves the decision to a dispatcher. The 112 India app listing does not describe a meeting point like this. We have not seen the control-room side of 112, so we cannot say whether something similar exists there.

### Pilot plan

This is a proposal. **Nobody has been recruited and no authority has agreed to it.**

- **Where:** one highway stretch in one district, with the district authority running sign-up, checks and training.
- **Who could be asked:** Aapda Mitra volunteers (this needs the district's agreement), dhaba and petrol pump staff, auto, taxi and tractor drivers, NSS and NCC students, and local health workers.
- **Why Aapda Mitra:** the government reported in December 2024 that 1,00,000 community volunteers had been trained in disaster rescue across 350 districts. [[7]](#sources) That training is for disasters. It does not mean they are trained to transport crash victims.
- **Languages:** these follow the pilot district. Odia would be added, and checked by native speakers, before any use in Odisha.
- **First step:** a review of the questions and rules by doctors and paramedics.

**Legal protection.** Section 134A of the Motor Vehicles Act says a Good Samaritan is not liable for injury to or death of a crash victim that results from their negligence while giving emergency help. [[8]](#sources) It covers a person who, in good faith, voluntarily and without expecting a reward, helps at the scene or takes the victim to hospital. [[9]](#sources) Under the 2020 rules, nobody can make them give their name or address. [[8]](#sources)

**Rah-Veer reward.** The Ministry of Road Transport and Highways' guidelines of April 2025 set an award of ₹25,000 per incident for a person who saves the life of a victim of a serious accident by giving immediate help and getting them to hospital within the golden hour. [[2]](#sources) The conditions include:

- The accident must involve a motor vehicle and be "serious": major surgery, at least three days in hospital, a brain or spinal cord injury, or death during treatment.
- The hospital and police certify the details, and a district committee approves each case.
- Several helpers of one victim share the amount. One person can be awarded at most five times a year.
- People who do not want to give their details cannot receive it.
- **The guidelines run only until 31 March 2026.** We found no official document extending the scheme, so it may no longer be open.

We promise nobody money. The guidelines do not say whether driving a victim to meet an ambulance, instead of to a hospital, would count.

**Open questions:**

- Insurance for volunteers, their vehicles and the people they carry.
- Volunteer safety on a dark or busy road.
- Whether section 134A covers a registered volunteer sent by a dispatcher, or a drive to a meeting point. This needs a lawyer.

## 3. How it works

### Approach

All times are minutes after the crash is reported.

- **Wait:** the ambulance drives to the crash, then to hospital.
- **Meet:** the volunteer drives to the crash. After the dispatcher decides and the victim is loaded, the volunteer drives towards the ambulance. The app tries each junction on the route and picks the one with the earliest paramedic contact.
- **Direct:** the volunteer drives to hospital. For comparison only.

Meet is suggested only if the volunteer can transport people, reaches the crash before the ambulance would, brings paramedic contact forward by at least 5 minutes, and does not make hospital arrival later. The dispatcher can send Meet only after the volunteer has arrived.

Volunteers are ordered like this: first those who can transport a victim and would arrive before the ambulance, then everyone else, each group by driving time. Only verified and available volunteers are asked.

### Architecture

```
 Reporter page ----+                                    +--> Mock SMS outbox
 Volunteer page ---+--> Spring Boot server -------------+
 Ambulance page ---+     |  incidents, offers, answers  |
 Dispatcher       -+     |                              +--> H2 database (inside the app)
 console (PIN)           v
                   RendezvousService --> TravelTimeService --> road network file
                         ^                                     (OpenStreetMap)
                         |
                   Simulator (same calculation, no web pages)
```

| Part | Where | What it does |
|---|---|---|
| Pages | `frontend/src/pages/` | Reporter, volunteer, ambulance, dispatcher and admin screens. They ask the server for news every 2 seconds |
| Wording | `frontend/src/i18n/` | One file per language. **The Hindi text is unverified**: no fluent speaker on the team has checked it yet |
| Server | `src/main/java/com/emergency/dispatch/` | Incidents, offers, answers and instructions |
| Routing | `src/main/java/com/emergency/dispatch/routing/` | Road travel times and the Wait, Meet and Direct comparison |
| Map data | `data/map/` | Roads, hospitals and made-up ambulance bases |

Each reporter, volunteer and ambulance link holds a long random token and opens only its own incident. Lists and admin pages need the dispatcher PIN. Every endpoint, status and rule is in [docs/INTERFACES.md](docs/INTERFACES.md).

### What existed before, and what was added

The team started from its own earlier project, saved at git tag `pre-hackathon`.

| | At `pre-hackathon` | Added for the hackathon |
|---|---|---|
| Purpose | General volunteer dispatch: request help, get a volunteer | Meeting an ambulance on the way after a road crash |
| Choosing volunteers | Nearest hub in a straight line, then one volunteer after another | Volunteer's own position, type and road travel time |
| Unanswered offers | Never expired | Expire after 30 seconds and pass on |
| Nobody available | Request stayed unassigned | Tried again when a volunteer becomes free |
| Map | A pin on online map images | Committed OpenStreetMap roads, routing and meeting points |
| Screens | Request, volunteer and admin pages | Reporter, volunteer link, ambulance, mock dispatcher and mock SMS pages, in English and Hindi where needed |
| Access | Open to everyone | Dispatcher PIN and one private link per person |
| Database | PostgreSQL, installed separately | H2 inside the app. PostgreSQL is optional |
| Analytics | Apache Superset dashboard | Removed |
| Evidence | None | Simulator |

Test results and known gaps from before the work are in [docs/BASELINE.md](docs/BASELINE.md). TODO (lead): after integration, check that every item in the right-hand column was finished.

## 4. Setup and run

TODO (lead): replace this draft with the final one-command way to run the app, tested on a clean copy.

**You need:** Java 21 or newer, and Node.js 20 or newer with npm. The first run also needs the internet to download libraries. There is no database to install.

```
git clone https://github.com/K-harsha-vardhan18/oops-ididit.git
cd oops-ididit
```

**1. Start the server** from the project folder. It listens on http://localhost:8080.

```powershell
.\mvnw.cmd spring-boot:run      # Windows
```
```sh
./mvnw spring-boot:run          # Mac or Linux
```

**2. Start the pages** in a second terminal, then open http://localhost:5173.

```
cd frontend
npm ci
npm run dev
```

Data is kept in memory, so it is lost when the server stops. Made-up demo volunteers are added at every start.

### Settings

All are optional environment variables.

| Name | Meaning |
|---|---|
| `DISPATCHER_PIN` | PIN for the dispatcher console and admin pages. If it is not set, the app makes one and prints it in the terminal |
| `PUBLIC_BASE_URL` | Address used in simulated messages. Default `http://localhost:8080` |
| `SPRING_PROFILES_ACTIVE` | `postgres` uses PostgreSQL instead of H2. Create a database called `volunteer_dispatch`, and set `DB_USERNAME` and `DB_PASSWORD`. Not tested since the hackathon work began |
| `VITE_USE_MOCK_API` | Set in `frontend/.env`. `true` makes the pages use made-up data without the server |

### Tests and builds

| Task | Command |
|---|---|
| Server tests | `.\mvnw.cmd test` |
| One test class | `.\mvnw.cmd test -Dtest=DispatchServiceTest` |
| Server package | `.\mvnw.cmd clean package`, then `java -jar target\volunteer-dispatch-1.0.0-SNAPSHOT.jar` |
| Page build | `npm run build` in `frontend`. Output goes to `frontend/dist/` |

On Mac or Linux, use `./mvnw` and `/` in paths. Test reports are written to `target/surefire-reports/`.

To follow the demo, or to test on a phone, see [docs/DEMO.md](docs/DEMO.md).

## 5. Data or components

### Data

| Data | Source | Licence |
|---|---|---|
| Roads and hospitals around Rairakhol, Odisha, including part of NH55 | © OpenStreetMap contributors | [Open Database License (ODbL)](https://www.openstreetmap.org/copyright) |
| Online map images behind the roads, when there is internet | OpenStreetMap | Credit shown on the map |
| Volunteers, phone numbers, ambulance bases | Made up for the demo | – |

TODO (lead), from the map step: download date, number of roads and junctions, kilometres of road, number of hospitals, and what was removed.

OpenStreetMap may miss roads or hospitals, and does not say which hospitals can treat serious injuries. The script and its output are in `data/map/`.

### Assumptions

These numbers are our guesses, **not measurements**. The results depend on them.

| Assumption | Value |
|---|---|
| Delay before the ambulance sets off | 3 minutes |
| Delay before the volunteer sets off | 2 minutes |
| Dispatcher's decision time | 2 minutes |
| Loading the victim | 3 minutes |
| Moving the victim to the ambulance | 3 minutes |
| Smallest gain worth suggesting Meet | 5 minutes |
| Driving speeds by type of road | `src/main/resources/travel-speeds.yml`. TODO (lead): copy the final values here |

The first six are in `src/main/resources/application.yml`.

### Libraries

Licences were read from the installed packages or the project's own files. Each library brings in others, which are listed in `pom.xml` and `frontend/package-lock.json`.

| Library | Used for | Licence |
|---|---|---|
| [Spring Boot](https://github.com/spring-projects/spring-boot) 3.4.1 | Server | Apache 2.0 |
| [H2](https://h2database.com/html/license.html) 2.3.232 | Database inside the app | MPL 2.0 or EPL 1.0 |
| [PostgreSQL JDBC driver](https://jdbc.postgresql.org/license/) 42.7.4 | Optional database | BSD 2-Clause |
| [Lombok](https://projectlombok.org/LICENSE) 1.18.38 | Less repeated Java code | MIT |
| [Maven Wrapper](https://github.com/apache/maven-wrapper) 3.3.2 | Builds the server without installing Maven | Apache 2.0 |
| JUnit 5.11.4, Mockito 5.14.2 | Tests | EPL 2.0, MIT |
| [React](https://github.com/facebook/react) 19 | Pages | MIT |
| [React Router](https://github.com/remix-run/react-router) 7 | Page addresses | MIT |
| [TanStack Query](https://github.com/TanStack/query) (react-query) 5 | Loading and refreshing data | MIT |
| [axios](https://github.com/axios/axios) 1 | Requests to the server | MIT |
| [Leaflet](https://github.com/Leaflet/Leaflet) 1.9.4 | Maps | BSD 2-Clause |
| [react-leaflet](https://github.com/PaulLeCam/react-leaflet) 5 | Leaflet inside React | Hippocratic License 2.1 |
| [Vite](https://github.com/vitejs/vite) 6 | Builds the pages | MIT |
| [Tailwind CSS](https://github.com/tailwindlabs/tailwindcss) 4 | Styling | MIT |
| [TypeScript](https://github.com/microsoft/TypeScript) 6, [oxlint](https://github.com/oxc-project/oxc) 1 | Checking the page code | Apache 2.0, MIT |

The Hippocratic License adds human-rights conditions to the permission to use react-leaflet, so it is not a standard open-source licence.

Licence for this project's own code: TODO (team).

### AI assistance

AI coding assistance (Claude Code) was used to plan and write code, tests, the Hindi text and documents, including this README.

### Sources

All opened on 25 December 2026.

| No. | Source | Used for |
|---|---|---|
| 1 | [Road Safety Hackathon 2027, IIT Madras](https://coers.iitm.ac.in/road-safety-hackathon-2027/) | Road death figures for 2024 |
| 2 | [Rah-Veer scheme guidelines, 21 April 2025](https://cdn.s3waas.gov.in/s31efa39bcaec6f3900149160693694536/uploads/2025/06/2025062533.pdf), Ministry of Road Transport and Highways, copy published by [East Khasi Hills district](https://eastkhasihills.gov.in/scheme/rah-veer-scheme/) | Golden hour, award, conditions and end date |
| 3 | [112 India on the App Store](https://apps.apple.com/in/app/112-india/id1441951304) | Volunteer sign-up and alerts |
| 4 | [Business Standard, 24 July 2025](https://www.business-standard.com/companies/start-ups/blinkit-expands-10-minute-ambulance-service-125072401442_1.html) | Blinkit in Gurugram |
| 5 | [IBTimes India, 13 November 2026](https://www.ibtimes.co.in/blinkit-launches-10-minute-ambulance-service-bengaluru-check-areas-covered-charges-how-book-908340) | Blinkit in Bengaluru |
| 6 | [Deccan Herald, 17 December 2025](https://www.deccanherald.com/india/centre-plans-to-give-ambulances-to-states-to-ensure-quick-help-for-highway-accident-victims-nitin-gadkari-3834568) | Highway ambulance plan |
| 7 | [Press Information Bureau, release 2082745](https://www.pib.gov.in/PressReleasePage.aspx?PRID=2082745) | Aapda Mitra numbers |
| 8 | [Press Information Bureau, release 1660551](https://pib.gov.in/PressReleasePage.aspx?PRID=1660551) | Section 134A and the 2020 rules |
| 9 | [Press Information Bureau, 4 February 2026](https://pib.gov.in/PressReleasePage.aspx?PRID=2223331) | Who counts as a Good Samaritan |

## 6. Results

TODO (lead): open with one sentence giving the main claim and its number, from the committed simulator run, marked as simulated. If there is no gain, say that.

- **Simulated results:** TODO. The simulator has not run yet.
- **Test conditions:** TODO.
- **Automated tests:** TODO, from the final run.
- **Timings from people trying the four questions:** TODO (team), real timings only.

### Where it fails or has not been tested

TODO (lead): complete this list from the simulator and the review.

- No phone signal at the crash.
- No volunteer nearby, or none who answers.
- The victim is trapped or may have a spine injury.
- Night, rain and fog: not tested.
- Driving speeds and delays are assumed.
- OpenStreetMap may have gaps.
- No real connection to 108 or 112.
- Helpers may be untrained, or their checks may be wrong.
- Everything is simulated. Nothing has been tested in the field.

## 7. Demo and pitch links

- **Demo video:** TODO
- **Pitch deck:** TODO

## 8. Team

TODO (team): names, and who built what.
