# Meet the Ambulance

A proof of concept for the Road Safety Hackathon 2027. It is a prototype for a demo, not a real emergency service. In an emergency in India, call 112.

**Status, 28 December 2026:** the whole demo works on one computer, and the simulator has run. Nothing has been tested in the field or on a real phone. Items marked TODO are for the team.

## 1. Theme and problem

**Theme 3: Emergency Care that Saves Crash Victims.**

After a crash on a rural road, the injured person waits while an ambulance drives out to them, and then travels to a hospital. If the ambulance starts far away, that wait can be long. Someone who lives or works nearby may be able to arrive first, but has no agreed way to help and no dispatcher telling them what to do.

- In 2024, rural areas had 70.8% of India's road deaths. National Highways had 36.6% of deaths on about 31% of accidents. [[1]](#sources)
- Crashes are becoming more deadly: 36.3 deaths per 100 accidents in 2024, up from 21.6 in 2005. [[1]](#sources)
- The Motor Vehicles Act calls the first hour after a serious injury the "golden hour", when quick medical care has the best chance of preventing death. [[2]](#sources)

**Who this is for:** people hurt on rural roads and highways where the ambulance has a long way to come.

**The claim we are testing:** a nearby volunteer can reach the victim before the ambulance and, when a dispatcher approves it, drive the victim to meet the ambulance on the way. This may shorten the time until a paramedic starts care. It is unproven. In our simulator, a volunteer often arrived first, but meeting the ambulance made little difference for a typical crash. Section 6 has the numbers.

**Field interview:** TODO (team): who was interviewed, when, where, and what they said, with their permission.

## 2. Solution overview

### What it does

1. The person at the crash calls 108 or 112 as usual. The dispatcher creates an incident and sends them a web link. A person can also start from an "Accident" button on the web page.
2. The reporter shares the location and answers four questions: do they react, are they breathing, is there heavy bleeding, are they trapped.
3. The app asks two verified volunteers at the same time, by road travel time: whoever can arrive first, and someone who can drive the victim and arrives before the ambulance. It can be the same person. An unanswered offer passes to the next volunteer after 30 seconds.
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
| Analytics page | **Mock.** Shows made-up incidents, not results and not the incidents in the console. Its targets are examples that no authority has set |

### Safety

**The four questions and the safety rules are a draft that no doctor or paramedic has validated.** They must be reviewed before anyone uses them for a real crash.

- The app never decides to move a victim. A dispatcher does.
- "Not sure" counts as the worse answer.
- If the victim is trapped, or nobody has answered that question, Meet is disabled.
- A neck or spine injury is always assumed possible, and the dispatcher is told so.
- If contact is lost before a Meet instruction arrives, the page shows: "Do not move them. Call 112."
- If something changes after Meet was sent, such as the victim turning out to be trapped, the dispatcher gets a red alert.
- When the reporter and the volunteer disagree, the volunteer's newest answer counts, even if the reporter answers later. The dispatcher then gets a red alert, but Meet is not blocked. This is one of the rules a doctor or paramedic should review.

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

Volunteers are asked in two searches at the same time, each by driving time. One asks everyone. The other asks only those who can transport a victim and would arrive before the ambulance. At most two people come: one for each search, or one person for both. Once a driver has accepted, only people who would arrive sooner are still asked. Only verified and available volunteers are asked.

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
| Simulator | `src/main/java/com/emergency/dispatch/sim/` | Runs the calculation on made-up crashes and writes `results/` |
| Pages | `frontend/src/pages/` | Reporter, volunteer, ambulance, dispatcher and admin screens. They ask the server for news every 2 seconds |
| Wording | `frontend/src/i18n/` | One file per language. **The Hindi text is unverified**: no fluent speaker on the team has checked it yet |
| Server | `src/main/java/com/emergency/dispatch/` | Incidents, offers, answers and instructions |
| Routing | `src/main/java/com/emergency/dispatch/routing/` | Road travel times and the Wait, Meet and Direct comparison |
| Map data | `data/map/` | Roads, hospitals and made-up ambulance bases |

The phone pages also work on a poor network. A link that was opened once opens again without a connection, and answers wait on the phone until they can be sent. The page also offers a ready-written text message, which is a mock.

Each reporter, volunteer and ambulance link holds a long random token and opens only its own incident. Lists and admin pages need the dispatcher PIN. Every endpoint, status and rule is in [docs/INTERFACES.md](docs/INTERFACES.md).

### What existed before, and what was added

The team started from its own earlier project, saved at git tag `pre-hackathon`.

| | At `pre-hackathon` | Added for the hackathon |
|---|---|---|
| Purpose | General volunteer dispatch: request help, get a volunteer | Meeting an ambulance on the way after a road crash |
| Choosing volunteers | Nearest hub in a straight line, then one volunteer after another | Volunteer's own position, type and road travel time |
| Unanswered offers | Never expired | Expire after 30 seconds and pass on |
| Nobody accepts | Request stayed unassigned | Asks again after 2 minutes those who did not answer, up to 3 times each. Asks a newly free volunteer straight away. Alerts the dispatcher |
| Map | A pin on online map images | Committed OpenStreetMap roads, routing and meeting points |
| Screens | Request, volunteer and admin pages | Reporter, volunteer link, ambulance, mock dispatcher and mock SMS pages, in English and Hindi where needed |
| Access | Open to everyone | Dispatcher PIN and one private link per person |
| Database | PostgreSQL, installed separately | H2 inside the app. PostgreSQL is optional |
| Analytics | Apache Superset dashboard | Superset removed. A page in the console shows made-up incidents instead |
| Evidence | None | Simulator |

Test results and known gaps from before the work are in [docs/BASELINE.md](docs/BASELINE.md).

## 4. Setup and run

**You need:** Java 21 or newer, as a JDK ([adoptium.net](https://adoptium.net)). Tested on Windows with Java 21 and 24. Nothing else has to be installed.

```
git clone https://github.com/K-harsha-vardhan18/volunteer-dispatch.git
cd volunteer-dispatch
```

**Windows:**

```powershell
.\scripts\run.cmd
```

**Mac or Linux** (the script has not been tried on either yet):

```sh
sh scripts/run.sh
```

Wait for the line "Started VolunteerDispatchApplication", then open http://localhost:8080. The terminal shows the dispatcher PIN. Press Ctrl+C to stop.

- The first run needs the internet to download libraries and Node.js. It took about 8 minutes on our laptop. Later starts take under 20 seconds.
- If port 8080 is in use, add another one: `.\scripts\run.cmd 8090`.
- Data is kept in memory, so it is lost when the app stops. Made-up demo volunteers are added at every start.
- If the build log mentions `EEXIST` and `npm-cache`, npm's shared folder on that computer is damaged. Set `npm_config_cache` to a new, empty folder and run the script again.

### Settings

All are optional environment variables.

| Name | Meaning |
|---|---|
| `DISPATCHER_PIN` | PIN for the dispatcher console and admin pages. If it is not set, the app makes one and prints it in the terminal |
| `PUBLIC_BASE_URL` | Address used in simulated messages. The run script sets it to the address it prints |
| `SERVER_PORT` | Port of the app. Default `8080` |
| `SPRING_PROFILES_ACTIVE` | `postgres` uses PostgreSQL instead of H2. Create a database called `volunteer_dispatch`, and set `DB_USERNAME` and `DB_PASSWORD`. Not tested since the hackathon work began. Start with an empty database: tables from an earlier version do not fit |
| `VITE_USE_MOCK_API` | Set in `frontend/.env`. `true` makes the pages use made-up data without the server |

### Tests and builds

| Task | Command (Windows) |
|---|---|
| Server tests | `.\mvnw.cmd test` |
| One test class | `.\mvnw.cmd test "-Dtest=DispatchServiceTest"` |
| Simulator | `.\mvnw.cmd -q spring-boot:run "-Dspring-boot.run.main-class=com.emergency.dispatch.sim.Simulator"` |
| Whole app as one file | `.\mvnw.cmd clean package` |
| Checks of the analytics numbers and the made-up data | `npm test` in `frontend` (needs Node.js 22.6 or newer) |
| Made-up incidents of the analytics page | `node scripts/make-analytics-sample.mjs` |
| Submission ZIP | `powershell -ExecutionPolicy Bypass -File scripts\make-zip.ps1` |
| Work on the pages | `.\mvnw.cmd spring-boot:run`, then `npm ci` and `npm run dev` in `frontend` (needs Node.js 20 or newer), and open http://localhost:5173 |

On Mac or Linux, use `./mvnw` and `sh scripts/make-zip.sh`. Test reports are written to `target/surefire-reports/`.

To follow the demo, or to test on a phone, see [docs/DEMO.md](docs/DEMO.md).

## 5. Data or components

### Data

| Data | Source | Licence |
|---|---|---|
| Roads and hospitals around Rairakhol, Odisha, including part of NH55 | © OpenStreetMap contributors | [Open Database License (ODbL)](https://www.openstreetmap.org/copyright) |
| Online map images behind the roads, when there is internet | OpenStreetMap, under its [tile usage policy](https://operations.osmfoundation.org/policies/tiles/) | Credit shown on the map |
| Volunteers, phone numbers, ambulance bases | Made up for the demo | – |
| Incidents on the analytics page | Made up. Minutes are taken from the simulated crashes in `results/one-at-a-time/main.csv`; dates, alerts and the growth in volunteers are invented | – |

The roads were downloaded on 25 December 2026: 909 junctions and road ends, 1,081 stretches and 759 km of road. Tracks and paths were left out, and so were roads that do not connect to the rest inside the area. There are 6 hospitals, 8 place names and 3 made-up ambulance bases, each beside a government hospital near NH55. Details are in [data/map/README.md](data/map/README.md).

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
| Time for a volunteer to answer an offer | 30 seconds |
| Volunteer's speed on trunk, primary and secondary roads | 50, 45 and 40 km/h |
| Volunteer's speed on tertiary, unclassified and residential roads | 35, 25 and 20 km/h |
| Ambulance's speed | 1.1 times the volunteer's |
| Straight line between a place and the nearest road | 10 km/h |

The delays are in `src/main/resources/application.yml` and the speeds in `src/main/resources/travel-speeds.yml`. The simulator adds its own assumptions, such as half of all volunteers saying yes. They are listed in [results/summary.md](results/summary.md).

### Libraries

Licences were read from the installed packages or the project's own files. Each library brings in others, which are listed in `pom.xml` and `frontend/package-lock.json`.

| Library | Used for | Licence |
|---|---|---|
| [Spring Boot](https://github.com/spring-projects/spring-boot) 3.4.1 | Server | Apache 2.0 |
| [Hibernate ORM](https://hibernate.org/orm/) 6.6.4 | Database access | LGPL 2.1 or later |
| [H2](https://h2database.com/html/license.html) 2.3.232 | Database inside the app | MPL 2.0 or EPL 1.0 |
| [PostgreSQL JDBC driver](https://jdbc.postgresql.org/license/) 42.7.4 | Optional database | BSD 2-Clause |
| [Lombok](https://projectlombok.org/LICENSE) 1.18.38 | Less repeated Java code | MIT |
| [Maven Wrapper](https://github.com/apache/maven-wrapper) 3.3.2 | Builds the server without installing Maven | Apache 2.0 |
| [frontend-maven-plugin](https://github.com/eirslett/frontend-maven-plugin) 2.0.2 | Builds the pages as part of the server build | Apache 2.0 |
| [Node.js](https://nodejs.org) 22.24.0 | Downloaded to build the pages; not part of the app | MIT |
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

The Hippocratic License adds human-rights conditions to the permission to use react-leaflet, so it is not a standard open-source licence. The licence texts of the libraries inside the pages are in [`frontend/public/third-party-licences.txt`](frontend/public/third-party-licences.txt), which the app also shows.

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

**In our simulation of 2,000 made-up crashes, sending volunteers brought the first helper after 8.5 minutes instead of 21.6 (median), but meeting the ambulance changed little for a typical crash: the median time to a paramedic went from 21.6 to 20.9 minutes.**

These numbers are simulated, not measured. Meet was suggested in only 11.3% of the crashes. Where it was suggested, a paramedic reached the victim 7.8 minutes sooner (median).

### Simulated results

2,000 crashes, 75 volunteers in the area, no extra ambulance delay. This was chosen as the main result before the first run.

| Minutes after the report | First helper, median | First helper, 90th pct. | Paramedic, median | Paramedic, 90th pct. | Hospital, median | Hospital, 90th pct. |
|---|---:|---:|---:|---:|---:|---:|
| Wait | 8.5 | 19.2 | 21.6 | 39.4 | 39.9 | 71.1 |
| Meet, where suggested; otherwise Wait | 8.5 | 19.2 | 20.9 | 37.0 | 37.9 | 66.3 |
| Direct (comparison only) | 8.7 | 19.7 | 26.5 | 52.9 | 34.2 | 64.1 |
| Ambulance alone, no volunteer | 21.6 | 39.4 | 21.6 | 39.4 | 39.9 | 71.1 |

"90th pct." means that 9 in 10 crashes are at or below this number. In Direct, the paramedic time is the arrival at hospital.

![Simulated minutes to first helper, paramedic contact and hospital](results/chart.svg)

| What happened | Share of crashes |
|---|---:|
| Meet was suggested | 11.3% |
| Meet was no better than Wait | 39.5% |
| A volunteer would arrive first, but may not drive a victim | 34.2% |
| No volunteer could help | 15.1% |

**Asking two volunteers instead of one**

Until 28 December 2026 the app asked one volunteer at a time, drivers first. Both ways ran on the same crashes, volunteers and random draws.

| | Before: one at a time | Now: nearest and driver |
|---|---:|---:|
| First helper, median | 10.6 min | 8.5 min |
| First helper, 90th percentile | 25.4 min | 19.2 min |
| Someone who can drive the victim arrives before the ambulance | 50.7% | 50.7% |
| Two volunteers accepted | – | 28.5% |

- **First help came sooner in 801 of the 2,000 crashes and later in none.**
- **It did not bring a paramedic or the hospital any closer.** Those times in the first table are the same as before, to a tenth of a minute. Of the 1,014 crashes where a driver arrives before the ambulance, the driver came 30 seconds sooner in six and at the same time as before in the rest.
- **The price is a second person on the road** in more than a quarter of the crashes. The simulation does not count their time or risk.

The old results are in [results/one-at-a-time/](results/one-at-a-time/summary.md).

**What this means**

- **The gain in first help comes from sending volunteers, not from Meet.**
- **Direct usually reached a hospital sooner than Meet.** This was so in 96.9% of the crashes where Meet was suggested, and in a third of them it was sooner than Meet reached a paramedic. One likely reason is that all our made-up ambulance bases are beside hospitals. We did not test others. What Direct does not give is a paramedic on the way, and the simulation cannot say which matters more for a victim.
- **Meet helps more when the ambulance is late.** With 20 minutes of extra delay it was suggested in 54.4% of crashes, and the median time to a paramedic went from 41.6 to 34.6 minutes.
- **Meet cannot look worse than Wait here,** because it is counted only when the calculation says it is better, and every simulated drive takes exactly the calculated time. Real drives will not.

### Conditions

- One area of 759 km of mapped roads around Rairakhol, Odisha. Crash points are spread evenly along the roads, not by where crashes really happen.
- Random volunteer positions. A quarter may drive a victim, and each says yes half of the time.
- Every ambulance is free and at its base.
- Asking again is not simulated. The app asks people who did not answer again after 2 minutes, but a simulated volunteer's yes or no is fixed, so asking twice would change nothing.
- Allowing vehicles to cross NH55 at every junction, or lowering all speeds by 20%, changed the share of crashes with Meet to 11.4% and 14.7%.

All 9 scenarios and every assumption are in [results/summary.md](results/summary.md). A second run gives identical files. The command is in section 4. The old order also still gives exactly the numbers it gave on 25 December.

### Tests

- **Automated:** 229 server tests pass (28 December 2026). They cover offers that expire, are rejected or are accepted twice, the rules for Meet, private links and the PIN, the routing on a small map worked out by hand, the two searches, asking again, and the demo scenario on the real map. One test plays 60 random groups of volunteers through the app and through the simulator, and checks that both choose the same people at the same time. 18 more tests check the analytics numbers and the made-up data used without the server. The pages themselves have no automated tests.
- **By hand and by script, on one Windows laptop:** the full demo in Chrome with several windows, reloading without a network, and restarting the server.
- **Submission ZIP:** unpacked into a new folder and started with one command, with only Java available to it.
- **Timings from people trying the four questions:** TODO (team), real timings only.

### Where it fails or has not been tested

**In a real emergency**

- **No phone signal:** the pages keep working once opened, but nothing reaches the dispatcher. A link that was never opened does not load.
- **No volunteer nearby, or none who answers:** the victim waits for the ambulance as today.
- **The victim is trapped or may have a spine injury:** Meet is disabled for a trapped victim. A spine injury cannot be ruled out with four questions, and moving the person could make it worse.
- **Untrained helpers, or helpers whose checks were wrong.** Verification is a tick box here. Nothing is really checked.
- **Night, rain and fog:** not tested.
- **No real connection to 108 or 112.** Ambulances do not report their position, so the app assumes that the ambulance heads for the meeting point from the start. In 4 of the 225 simulated crashes with Meet, it would already have passed or missed that point.

**In the data**

- Driving speeds and delays are guesses.
- OpenStreetMap may miss roads and hospitals. It shows few places to cross NH55, which causes long detours. Hospitals and bases outside the area are ignored.

**In the prototype**

- Not tested on a real phone, with real GPS, on Mac or Linux, or with PostgreSQL.
- A volunteer who does not answer is asked at most 3 times about one crash. After that, only a volunteer who becomes free is asked.
- Wrong PINs can be tried without limit.
- The Hindi text has not been checked by a fluent speaker, and there are no recordings yet.
- Everything is simulated. Nothing has been tested in the field.

## 7. Demo and pitch links

- **Demo video:** [demo/meet-the-ambulance-demo.mp4](demo/meet-the-ambulance-demo.mp4) (92 seconds, captions, no sound). It shows one made-up crash in the real app. The place was chosen because Meet is suggested there
- **Pitch deck:** TODO

## 8. Team

TODO (team): names, and who built what.
