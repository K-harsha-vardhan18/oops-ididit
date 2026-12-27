# Demo script

A draft for a 2-minute video: 20 seconds on the problem, 70 on the product, 30 on the impact.

**Status:** the product part, with two volunteers, was clicked through in a desktop browser on 28 December 2026. It has not been timed since the second volunteer was added, and never with a person speaking or on a real phone. With one volunteer, the clicks alone took 37 of the 70 seconds. Items marked **CHECK** are still open.

## Safety while testing and filming

- **Never complete a call on the "Call 112" button.** It is a real link to the real emergency number, and a phone or laptop may open its calling app. Show the button, but do not tap it.
- The call links in the dispatcher console use made-up numbers such as `0000000001`. Do not tap those either.
- Use only made-up names, numbers and places. Do not film a real crash or a real victim.
- Keep the MOCK labels and "Prototype for a demo. Not a real emergency service." in the shot.

## Before filming

1. Start the app with a PIN you choose. Restarting clears all data, so each take starts clean.

   ```powershell
   $env:DISPATCHER_PIN = "<choose-a-pin>"
   .\scripts\run.cmd
   ```

   Wait for "Started VolunteerDispatchApplication", then use Chrome or Edge at `http://localhost:8080`. Do this well before filming: the first run downloads libraries and can take several minutes.

2. Open five separate browser windows and put them side by side:

   | Window | Page | Opened from |
   |---|---|---|
   | A. Dispatcher (MOCK) | `/dispatcher` | Type the address, then enter the PIN |
   | B. Reporter | `/r/<token>` | Link in the mock SMS outbox |
   | C1. Nearest volunteer, Demo First Aider | `/v/<token>` | Link after **Nearest** on the incident page in window A |
   | C2. Driver, Demo Driver One | `/v/<token>` | Link after **Driver** on the incident page in window A |
   | D. Ambulance (made-up position) | `/a/<token>` | Link on the incident page in window A |

   All links are on the incident page in window A, under **People**. The volunteers' links are also in the outbox, but the messages do not say which one is for the driver. Keep the window you are using in front: browsers slow down pages in hidden tabs, and the console marks answers as received only while it is visible. Keep `/dispatcher/sms` (the mock SMS outbox) open in a second tab of window A. Make windows B, C1, C2 and D narrow, like a phone.

3. The demo crash is at 20.90441, 84.49491, on a side road south-east of Kishorenagar. In window A, **Use the demo place (made up)** fills it in. `DemoScenarioTest` checks that both volunteers are asked and that Meet is suggested there. The estimated minutes after the report are:

   | | Paramedic reaches the victim | Victim reaches a hospital |
   |---|---|---|
   | Wait | 49 | 73 |
   | Meet | 30 | 36 |
   | Direct (comparison only) | 33 | 33 |

   **This place was chosen because Meet is suggested there.** At most places it is not, so never present these minutes as a typical result. Direct reaches the hospital slightly sooner here, and a judge may ask about it: Meet brings a paramedic to the victim sooner, and the ambulance crew then continues the journey.

   These minutes count only the driver. The first aider starts about 2 minutes' drive away and the driver about 3.

4. Practise twice. Both offers expire after 30 seconds, so open both volunteer links soon after the location is sent.

## The script

### 0:00–0:20 The problem

| Time | On screen | Say |
|---|---|---|
| 0:00 | A rural stretch of highway, or the map of the demo area. TODO: the team's own footage | "In 2024, rural areas had 70.8 percent of India's road deaths." |
| 0:08 | The demo map with the made-up ambulance base and a crash far from it | "On a rural road, the ambulance may start a long way off. Someone nearby could get there sooner." |
| 0:15 | Title: Meet the Ambulance | "We are testing whether a volunteer and the ambulance can meet on the way." |

Source for the figure: the [Road Safety Hackathon 2027 page](https://coers.iitm.ac.in/road-safety-hackathon-2027/), Theme 1, opened on 25 December 2026. Show the source on screen.

### 0:20–1:30 The product

| Time | Window | Click | What should appear | Say |
|---|---|---|---|---|
| 0:20 | A | Enter a made-up number, choose **Use the demo place (made up)**, then **Create incident** | New incident, marked MOCK. Its first instruction is Stay. The 30 seconds for both volunteers start now | "The reporter calls 108 or 112 as usual. This mock dispatcher console creates the incident." |
| 0:25 | A, SMS outbox | Open the reporter's link in window B | A simulated message with a link | "The link goes out by simulated SMS. There is nothing to install." |
| 0:29 | B | Show the page | "Looking for a volunteer nearby…" and "Do not move them" | "The reporter can also mark the place on a map." |
| 0:34 | A, incident page | Open the **Nearest** link in window C1 and the **Driver** link in window C2 | Two offers, each with a countdown, driving time and duties | "The app asks two verified volunteers at once: the nearest one, and the nearest who can drive the victim. Both are made up." |
| 0:39 | C1, then C2 | **Accept** in both | Window B: "A volunteer is on the way." Window A: **Nearest** and **Driver**, both accepted | "No answer in 30 seconds, and the next one is asked." |
| 0:43 | B | Answer the four questions: Yes, Yes, No, No. Tap the Hindi switch once | Each answer appears in window A. Window B shows "Dispatcher received" | "Four questions, each sent as soon as it is tapped, in English or Hindi." |
| 0:54 | C1, then C2 | **I have arrived** in both. In C2, check the four answers: Yes, Yes, No, No | The driver's answers in window A. The instruction is still "Do not move them. Wait for instructions." | "The default is always: do not move them. If the two volunteers disagree, the worse answer counts." |
| 1:03 | A | Point at **Wait, Meet and Direct**. Select **Meet** in the table to see its route | Wait, Meet and Direct times and routes, and "The estimated times are better with Meet" | "The app compares waiting with meeting. The dispatcher decides." |
| 1:12 | A | Choose **Meet…**, tick both boxes, then **Send Meet** | Window C2: "Drive the victim to the meeting point." Window C1: "The other volunteer is driving the victim to the meeting point. You are not driving." Window D: "Go to the meeting point." | "The dispatcher checks the answers by phone, then confirms. The app never does this by itself." |
| 1:21 | B, C1, C2 and D | **Got it** in each | Window A shows who has acknowledged, each volunteer separately | "If someone does not confirm within 30 seconds, the dispatcher sees it." |

The phone check is only said in the video. Do not place a call.

**CHECK** in the running app:

- Practise the timing with someone speaking. There are more clicks than before. Pages refresh every 2 seconds.
- "Dispatcher received" appears only while window A is really visible on the screen, not behind another window or in a hidden tab.
- The Hindi text. Switching works in the middle of the questions, but no fluent speaker has checked the wording. TODO: get it checked before filming.

If time is short, cut the Hindi switch first, then the driver's answers to the first three questions. The driver must always answer "Are they trapped?", or Meet stays disabled. Do not cut "Do not move them", the voice check or the confirm step.

### 1:30–2:00 The impact

| Time | On screen | Say |
|---|---|---|
| 1:30 | Chart from `results/` | "In 2,000 simulated crashes, a typical first helper came after 11 minutes instead of 22. Meeting the ambulance was suggested in only 11 percent." |
| 1:42 | The table "What happened" from section 6 of `README.md` | "There, a paramedic was reached about 8 minutes sooner. For a typical crash it changed little, and driving straight to hospital was usually faster." |
| 1:50 | The pilot plan in one line | "These are simulated results, not a field test. No doctor or paramedic has validated the questions and rules. The next step would be medical review, then one highway stretch in one district." |

**CHECK:** these numbers were simulated with one volunteer asked at a time, as the app did before. Do not film this part until the simulator has been run with two.

The numbers come from [results/summary.md](../results/summary.md). Do not round them in our favour, and do not leave out the weak result: a judge will find it in the README.

If a doctor or paramedic reviews the rules before filming, only a team member may change that line.

## Extra scenarios to rehearse

Not for the video, but useful if a judge asks.

| Try this | Expected |
|---|---|
| Let an offer run out | "This offer has expired." The next volunteer of the same search gets a message, if there is one |
| Accept only as the first aider and reject as the driver | The incident is assigned. Window A says "No driver found" as plain text, and Meet stays disabled |
| Arrive and answer only as the first aider | Meet stays disabled: the driver must arrive and check "Are they trapped?" themselves |
| Answer differently in the two volunteer windows | The worse answer counts. The other one is listed under "Other answers" |
| Tap **I cannot continue** as either volunteer after Meet was sent | The other volunteer stays. Everyone goes back to "do not move them" and must tap **Got it** again |
| Look for **Victim handed over** as the first aider after Meet was sent | The button is gone. Only the driver or the dispatcher can finish the incident |
| Accept after it ran out | Refused |
| Reject every offer | Reporter sees "No volunteer yet. Stay here and call 108 or 112." The dispatcher sees a red alert, "No volunteer has accepted" |
| Let every offer run out, then wait 2 minutes | The same alert, then both volunteers get a new message. The alert goes away when someone accepts |
| Answer Yes or Not sure to "Are they trapped?" | Meet is disabled |
| Answer No or Not sure to "Are they breathing?" | A prominent alert for the dispatcher |
| Tap **Victim is worse** | Alert for the dispatcher |
| Change the location after Meet was sent | Everyone goes back to "do not move them" and must tap **Got it** again |
| Stop the server while the reporter page is open and no Meet was sent | "Do not move them. Call 112." |
| Reload the reporter or volunteer page while the server is stopped | The page still opens, and answers wait until the server is back. Restarting the app clears all data, so the old link then says that it does not work |
| Answer "trapped: Yes" as either volunteer after Meet was sent | A red alert for the dispatcher |
| Open `/dispatcher` without the PIN | No incident data |

Apart from the reload, the server's part of each row has an automated test. There are no automated tests of the pages. The page texts, and stopping the server, were tried by hand on 25 December 2026, before there were two volunteers. On 28 December, the rows about different answers, a driver who leaves, and the missing button were tried by hand.

## Testing on a real phone

Browsers give a page your location, and allow offline pages, only over HTTPS or on `localhost`. A phone opening `http://<laptop address>:8080` gets neither. Marking the place on the map still works.

A tunnel gives your laptop a temporary HTTPS address. One option is [Cloudflare Quick Tunnels](https://developers.cloudflare.com/tunnel/get-started/quick-tunnels/). Its documentation (opened on 25 December 2026) says it needs no account or domain, is meant for testing and development, has no uptime guarantee, and gives a new address each time. It does need the `cloudflared` program to be installed.

**While the tunnel runs, the prototype is on the public internet.** Anyone with the address can open it, and anyone can report an incident without a PIN.

- Set `DISPATCHER_PIN` to something long that you use nowhere else.
- Enter only made-up data. Traffic passes through Cloudflare.
- "Share my location" sends the phone's real position. To avoid that, mark a place on the map instead. The demo roads cover only the area around Rairakhol, so a real position elsewhere is unlikely to give a route.
- Stop the tunnel as soon as you finish.

Steps:

1. Start the tunnel. It prints an address ending in `trycloudflare.com`.

   ```powershell
   cloudflared tunnel --url http://localhost:8080
   ```

2. In a second terminal, start the app with that address, so the links in simulated messages work on the phone.

   ```powershell
   $env:DISPATCHER_PIN = "<a long PIN>"
   $env:PUBLIC_BASE_URL = "https://<your-address>.trycloudflare.com"
   .\scripts\run.cmd
   ```

3. On the phone, open the `https://` address. Use the simulated messages on the laptop to get the reporter, volunteer and ambulance links.
4. When finished, press Ctrl+C in the tunnel's terminal, then stop the app.

**CHECK:** these steps have not been tried.
