# Simulation results

**Everything on this page is simulated.** The crashes, volunteers and ambulance bases are made up. Speeds and delays are assumptions, not measurements. Nothing here was measured on a real road.

Written by the simulator. Do not edit by hand. How to run it: [README.md](README.md).

Volunteers are asked as the app does it now: the nearest one, and the nearest who can drive the victim, at the same time. The results with the old order, one volunteer at a time, are in [one-at-a-time/](one-at-a-time/summary.md).

## Main result

2,000 crashes, 75 volunteers in the area, no extra ambulance delay. This scenario was chosen as the main result before the first run.

- **Meet was suggested in 11.3% of the crashes** (225 of 2,000). In all others it counts as Wait.
- **Median time to paramedic contact over all crashes:** 21.6 minutes with Wait, 20.9 with Meet. The median hardly moves, because Meet is suggested in only 11.3% of the crashes.
- **90th percentile:** 39.4 minutes with Wait, 37.0 with Meet.
- **Only where Meet was suggested:** paramedic contact came 7.8 minutes earlier than Wait (median).
- **Direct compared with Meet:** in 96.9% of the crashes where Meet was suggested (218 of 225), the volunteer driving straight to a hospital would have got there sooner than Meet. In 75 of the 225 (33.3%) even before Meet reached a paramedic.
- **First helper at the crash:** median 8.5 minutes with volunteers, 21.6 with the ambulance alone. This comes from sending volunteers at all, not from Meet.

![Simulated minutes to first helper, paramedic contact and hospital](chart.svg)

Minutes after the crash was reported, over all 2,000 crashes:

| | First helper, median | First helper, 90th pct. | Paramedic contact, median | Paramedic contact, 90th pct. | Hospital, median | Hospital, 90th pct. |
|---|---:|---:|---:|---:|---:|---:|
| Wait | 8.5 | 19.2 | 21.6 | 39.4 | 39.9 | 71.1 |
| Meet | 8.5 | 19.2 | 20.9 | 37.0 | 37.9 | 66.3 |
| Direct | 8.7 | 19.7 | 26.5 | 52.9 | 34.2 | 64.1 |
| Ambulance alone | 21.6 | 39.4 | 21.6 | 39.4 | 39.9 | 71.1 |

- **Wait:** the ambulance drives to the crash. A volunteer may arrive first and stay with the victim.
- **First helper:** whoever arrives first. Meet and Direct use the times of the driver.
- **Meet:** follows the app's suggestion rule. Where Meet is not suggested, it counts as Wait.
- **Direct:** a transporter drives the victim to hospital. If no transporter accepted, it counts as Wait. If one accepted, it counts even when they arrive after the ambulance. It never meets a paramedic on the way, so contact is the arrival at hospital. It is a comparison only: the app never gives it as an instruction.
- **Ambulance alone:** no volunteer at all. Contact and hospital are the same as Wait, because in Wait the volunteer does not drive the victim.
- **Percentiles:** half of the crashes are at or below the median, and 9 in 10 at or below the 90th percentile. Values between two crashes are interpolated in a straight line (the same method as PERCENTILE.INC in Excel).

No crash was left out: every one had a road route from an ambulance base and to a hospital.

## Old and new order

Both orders ran on the same crashes, volunteers and random draws. Only the order of asking differs.

| Main result | Old: one at a time | New: nearest and driver |
|---|---:|---:|
| First helper, median minutes | 10.6 | 8.5 |
| First helper, 90th percentile | 25.4 | 19.2 |
| Someone who can drive the victim arrives before the ambulance | 50.7% | 50.7% |
| Any volunteer arrives before the ambulance | 83.7% | 84.9% |
| Two volunteers accepted | 0.0% | 28.5% |
| Two volunteers accepted, and both arrive before the ambulance | 0.0% | 27.5% |
| Meet suggested | 11.3% | 11.3% |
| Paramedic contact with Wait, median minutes | 21.6 | 21.6 |
| Hospital with Wait, median minutes | 39.9 | 39.9 |
| Paramedic contact with Meet, median minutes | 20.9 | 20.9 |
| Hospital with Meet, median minutes | 37.9 | 37.9 |
| Paramedic contact with Direct, median minutes | 26.5 | 26.5 |
| Hospital with Direct, median minutes | 34.2 | 34.2 |

In all 9 scenarios:

| Scenario | First helper, median, old | First helper, median, new | First helper, 90th pct., old | First helper, 90th pct., new | Driver before the ambulance, old | Driver before the ambulance, new | Two volunteers accepted, new |
|---|---:|---:|---:|---:|---:|---:|---:|
| 25 volunteers, no extra ambulance delay | 13.9 | 13.3 | 31.6 | 30.4 | 22.6% | 22.6% | 7.6% |
| 25 volunteers, ambulance 10 minutes later | 18.7 | 15.5 | 37.7 | 33.2 | 45.6% | 45.6% | 24.3% |
| 25 volunteers, ambulance 20 minutes later | 23.2 | 15.9 | 42.6 | 34.7 | 62.6% | 62.6% | 39.8% |
| 75 volunteers, no extra ambulance delay (**main**) | 10.6 | 8.5 | 25.4 | 19.2 | 50.7% | 50.7% | 28.5% |
| 75 volunteers, ambulance 10 minutes later | 14.9 | 9.0 | 32.7 | 20.3 | 80.6% | 80.6% | 55.6% |
| 75 volunteers, ambulance 20 minutes later | 17.3 | 9.0 | 36.1 | 20.5 | 92.0% | 92.0% | 66.2% |
| 225 volunteers, no extra ambulance delay | 8.4 | 5.5 | 20.2 | 11.4 | 78.9% | 78.9% | 55.7% |
| 225 volunteers, ambulance 10 minutes later | 10.1 | 5.5 | 23.1 | 11.6 | 97.4% | 97.4% | 72.1% |
| 225 volunteers, ambulance 20 minutes later | 10.3 | 5.5 | 24.0 | 11.6 | 99.8% | 99.8% | 73.8% |

## Where Meet helped, and where it did not

Every crash of the main result is in exactly one row.

| What happened | Crashes | Share |
|---|---:|---:|
| Meet was suggested | 225 | 11.3% |
| Meet was no better: a transporter would arrive before the ambulance, but the rule did not suggest Meet | 789 | 39.5% |
| Meet was not possible: a helper or first aider would arrive before the ambulance, but may not drive the victim, and no transporter would | 684 | 34.2% |
| No volunteer could help: nobody accepted, or everyone who accepted would arrive after the ambulance | 302 | 15.1% |

Rules that failed in the 789 crashes where Meet was no better (one crash can fail several):

- Paramedic contact would be less than 5 minutes earlier, or not earlier at all: 779 (98.7%)
- Hospital arrival would be later than with Wait: 334 (42.3%)

## Only the crashes where Meet was suggested

These 225 crashes were picked by the rule because Meet looks better there. This table does not describe a typical crash.

| Minutes saved against Wait | Median | 90th pct. (1 in 10 saves more) |
|---|---:|---:|
| To paramedic contact | 7.8 | 13.1 |
| To hospital | 13.4 | 24.3 |

Direct would have reached a hospital sooner than Meet in 218 of them (96.9%), and in 75 (33.3%) even before Meet reached a paramedic. Every made-up ambulance base is beside a hospital, so the road towards the ambulance is often also the road towards a hospital, and Direct saves the transfer.

## All 9 scenarios

The same crashes and the same random draws are used in every row. A lower density uses the first volunteers of the higher one. Times are minutes to paramedic contact.

| Scenario | Meet suggested | Meet no better | Volunteer may not drive | No volunteer could help | Wait, median | Meet, median | Wait, 90th pct. | Meet, 90th pct. | Saved where suggested, median | Direct at hospital sooner, where suggested |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 25 volunteers, no extra ambulance delay | 3.7% | 19.0% | 38.1% | 39.4% | 21.6 | 21.4 | 39.4 | 39.0 | 7.4 | 97.3% |
| 25 volunteers, ambulance 10 minutes later | 10.9% | 34.7% | 42.6% | 11.9% | 31.6 | 30.2 | 49.4 | 48.1 | 8.6 | 98.2% |
| 25 volunteers, ambulance 20 minutes later | 26.0% | 36.6% | 33.2% | 4.2% | 41.6 | 37.8 | 59.4 | 56.6 | 9.2 | 98.5% |
| 75 volunteers, no extra ambulance delay (**main**) | 11.3% | 39.5% | 34.2% | 15.1% | 21.6 | 20.9 | 39.4 | 37.0 | 7.8 | 96.9% |
| 75 volunteers, ambulance 10 minutes later | 27.9% | 52.7% | 18.5% | 0.9% | 31.6 | 27.9 | 49.4 | 44.6 | 9.0 | 97.8% |
| 75 volunteers, ambulance 20 minutes later | 54.4% | 37.7% | 7.9% | 0.2% | 41.6 | 34.6 | 59.4 | 52.3 | 10.2 | 99.2% |
| 225 volunteers, no extra ambulance delay | 23.8% | 55.2% | 16.6% | 4.5% | 21.6 | 19.9 | 39.4 | 34.1 | 8.0 | 98.1% |
| 225 volunteers, ambulance 10 minutes later | 48.2% | 49.3% | 2.6% | 0.0% | 31.6 | 26.0 | 49.4 | 41.1 | 9.9 | 99.3% |
| 225 volunteers, ambulance 20 minutes later | 77.7% | 22.1% | 0.2% | 0.0% | 41.6 | 31.7 | 59.4 | 44.5 | 11.8 | 99.3% |

Minutes to first helper and to hospital are in [summary.csv](summary.csv).

## Checks on the main result

Checks 1 and 2 repeat the main result with one thing changed. Times are minutes to paramedic contact.

| Run | Meet suggested | Meet no better | Volunteer may not drive | No volunteer could help | Wait, median | Meet, median | Wait, 90th pct. | Meet, 90th pct. | Saved where suggested, median | Direct at hospital sooner, where suggested |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Main result | 11.3% | 39.5% | 34.2% | 15.1% | 21.6 | 20.9 | 39.4 | 37.0 | 7.8 | 96.9% |
| Check 1: NH55 can be crossed at every junction | 11.4% | 40.6% | 33.8% | 14.3% | 21.4 | 20.7 | 39.4 | 36.9 | 7.6 | 97.8% |
| Check 2: all speeds 20% lower | 14.7% | 35.4% | 34.2% | 15.8% | 26.3 | 25.0 | 48.6 | 45.1 | 9.0 | 94.5% |

**Check 1.** Almost all of NH55 is mapped as two one-way carriageways with few links between them, so vehicles may have to make long detours. For this check, 47 short links were added: one from every junction on one carriageway that had no link to the other.

**Check 2.** Both vehicles are slowed down by the same share, on and off the road. The delays in minutes stay the same.

**Check 3: can the ambulance still get to the meeting point?** The calculation assumes that it heads there from the start. In real life it drives towards the crash until the dispatcher decides. Of the 225 crashes where Meet was suggested, by the time of the decision the ambulance had passed the meeting point, or taken a road that does not lead there in time, in **4 (1.8%)**.

If the ambulance then went to the same meeting point from where it was, contact would still be at least 5 minutes earlier than Wait in 1 of these 4, and earlier at all in 1. The results above do not correct for this, so they can be too good for these crashes.

## Assumptions

The settings in the first table were fixed in section 12 of [docs/INTERFACES.md](../docs/INTERFACES.md) before the first run. None are measurements. Later, only the order of asking changed, to follow the app.

| Setting | Value |
|---|---|
| Random seed | 2027 |
| Crash points | 2,000, spread evenly over 650.5 km of mapped roads. Residential roads are left out |
| Volunteers in the area | 25, 75, 225, at random points on all 759.4 km of mapped roads. New positions are drawn for every crash |
| Type of each volunteer | 50% helper, 25% first aider, 25% transporter. Only transporters may drive a victim |
| Chance that a volunteer accepts an offer | 50% |
| Cost of each offer that is not accepted | 0.5 minutes, only in the search that made it |
| Extra ambulance delay | 0, 10, 20 minutes |

The app's own settings, from `application.yml`:

| Setting | Minutes |
|---|---:|
| From the report until the ambulance starts driving | 3 |
| From the report until the volunteer starts driving, before unanswered offers are added | 2 |
| From the volunteer's arrival until the dispatcher's instruction | 2 |
| Getting the victim into a vehicle | 3 |
| Moving the victim from the volunteer's vehicle to the ambulance | 3 |
| Smallest gain in paramedic contact for which Meet is suggested | 5 |

The app's own speeds, from `travel-speeds.yml`:

| Road class | km/h |
|---|---:|
| trunk | 50 |
| primary | 45 |
| secondary | 40 |
| tertiary | 35 |
| unclassified | 25 |
| residential | 20 |
| Straight line between a place and the nearest road | 10 |

The ambulance drives at 1.1 times these speeds and the volunteer at 1 times.

## What this does not show

- **Nothing about survival or injuries.** Only times are compared. Moving an injured person can cause harm, and that is not counted here.
- **Meet cannot look worse than Wait here.** It is counted only when the calculation says it is better, and the simulator lets every drive take exactly the calculated time. Real drives will not.
- **Crash places are not real.** They are spread evenly by road length, not by where crashes happen. On NH55 both carriageways count, so it gets about twice the crashes of a single road.
- **Every ambulance is free and at its base.** A busy ambulance is only covered by the extra-delay scenarios. The bases are made up.
- **The victim's condition is ignored.** In the app, a trapped victim or a dispatcher's decision can rule Meet out, so it would be used less often than here.
- **Only this area.** Roads, bases and hospitals outside the map are ignored, and some village roads may be missing.
- **Asking again is not simulated.** In the app, volunteers who do not answer are asked again after 2 minutes. Here a volunteer's yes or no is fixed, so asking twice would change nothing.

Road, hospital and place data © OpenStreetMap contributors, Open Database Licence (ODbL) 1.0, https://www.openstreetmap.org/copyright.
