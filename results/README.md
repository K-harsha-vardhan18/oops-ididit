# Simulation results

**Everything here is simulated.** The crashes, volunteers and ambulance bases are made up, and all speeds and delays are assumptions. Start with [summary.md](summary.md).

## How to run it

You need Java 21 or newer. Run this from the project folder. It takes one to two minutes, needs no database, and replaces the files marked "written by the run".

Mac, Linux or Git Bash:

```sh
./mvnw -q spring-boot:run -Dspring-boot.run.main-class=com.emergency.dispatch.sim.Simulator
```

Windows PowerShell (the quotes are needed):

```powershell
.\mvnw.cmd -q spring-boot:run "-Dspring-boot.run.main-class=com.emergency.dispatch.sim.Simulator"
```

The random seed is fixed, so every run writes identical files. After a run, `git status` shows no change unless the code, the settings or the map changed.

The simulator uses the same map, travel times and Wait, Meet and Direct calculation as the app. Its settings were fixed before the first run, in section 12 of [docs/INTERFACES.md](../docs/INTERFACES.md).

Every run asks volunteers in two ways, on the same crashes: as the app does now (nearest and driver at the same time), and as it did until 28 December 2026 (one at a time). The first set of files is in this folder, the second in [one-at-a-time/](one-at-a-time/summary.md).

## Files

| File | What it is | Written by the run |
|---|---|---|
| `summary.md` | The results in plain words, with every assumption | Yes |
| `chart.svg` | The main result as a picture | Yes |
| `summary.csv` | All numbers for the 9 scenarios and the checks, one row per run | Yes |
| `main.csv` | The main result, one row per crash | Yes |
| `one-at-a-time/` | The same four files for the old asking order | Yes |
| `README.md` | This page | No |

All times are minutes after the crash was reported.

## Words

| Word | Meaning |
|---|---|
| Wait | The ambulance drives to the crash. A volunteer may arrive first |
| Meet | A transporter drives the victim to meet the ambulance. Where the rule does not suggest it, Meet has the same times as Wait |
| Direct | A transporter drives the victim to hospital. If no transporter accepted, it has the same times as Wait. Comparison only, never an instruction |
| Ambulance alone | No volunteer at all |
| First helper | A volunteer or the ambulance at the crash, whichever is first. In Direct, the first volunteer |
| Contact | The victim and an ambulance crew are in the same place. In Direct, the arrival at hospital |
| Transporter | A volunteer who may drive a victim. Helpers and first aiders may not |
| p90 | 90th percentile: 9 in 10 crashes are at or below it. Values between two crashes are interpolated in a straight line |

## Columns of `main.csv`

| Column | Meaning |
|---|---|
| `crash` | Number of the crash, from 1 |
| `latitude`, `longitude` | Where it is |
| `road_class`, `road_ref` | Road type in OpenStreetMap, and road number if it has one |
| `left_out_reason` | Why the crash is not counted. Empty if it is counted |
| `ambulance_base` | The base with the shortest drive to the crash |
| `offers_unanswered` | Volunteers who were asked and did not accept, in both searches together |
| `volunteer_tier` | `HELPER`, `FIRST_AIDER` or `TRANSPORTER`: the volunteer who accepted. If two did, the driver. Empty if nobody did |
| `volunteer_arrival_min`, `ambulance_arrival_min` | Arrival of that volunteer and of the ambulance at the crash |
| `group` | See below |
| `rules_failed` | Every suggestion rule that failed, separated by spaces. The names are explained below |
| `wait_…`, `meet_…`, `direct_…`, `ambulance_alone_…` | Minutes to first helper, contact and hospital for each option |
| `meeting_point`, `meeting_latitude`, `meeting_longitude` | Where they meet. Only if Meet was suggested |
| `ambulance_passed_or_missed` | Check 3: `yes` if the ambulance can no longer be at the meeting point in time when the dispatcher decides. Only if Meet was suggested |
| `contact_from_real_position_min` | Contact if the ambulance drives to that meeting point from where it is at the decision. Only if Meet was suggested |
| `second_volunteer_tier`, `second_volunteer_arrival_min` | The other volunteer, who does not drive. Empty if there is none. Not in the old files |

| `group` | Meaning |
|---|---|
| `MEET_SUGGESTED` | The rule suggests Meet |
| `MEET_NO_BETTER` | A transporter would arrive before the ambulance, but the rule does not suggest Meet |
| `VOLUNTEER_MAY_NOT_DRIVE` | A helper or first aider would arrive before the ambulance, and no transporter would |
| `NO_VOLUNTEER_COULD_HELP` | Nobody accepted, or everyone who accepted would arrive after the ambulance |

| `rules_failed` | Meaning |
|---|---|
| `NO_VOLUNTEER` | Nobody accepted |
| `NOT_TRANSPORTER` | The volunteer may not drive a victim |
| `VOLUNTEER_NOT_BEFORE_AMBULANCE` | The volunteer would not arrive before the ambulance |
| `NO_ROUTE` | There is no junction to meet at on the way |
| `GAIN_TOO_SMALL` | Paramedic contact would not be earlier by the minimum gain |
| `HOSPITAL_LATER` | Arrival at hospital would be later than with Wait |

## Columns of `summary.csv`

| Column | Meaning |
|---|---|
| `run` | `main`, the other scenarios by name, then `check-nh55` and `check-speeds` |
| `change` | What differs from the app's own map and speeds |
| `volunteers`, `extra_ambulance_delay_min` | The scenario |
| `crashes_counted`, `crashes_left_out` | Crashes in the numbers, and crashes without a road route |
| `<option>_<measure>_median_min`, `<option>_<measure>_p90_min` | Median and 90th percentile over all counted crashes |
| `meet_suggested`, `no_volunteer_could_help`, `meet_no_better`, `volunteer_may_not_drive` | Number of crashes in each group |
| `suggested_contact_saved_…`, `suggested_hospital_saved_…` | Minutes saved against Wait, only where Meet was suggested |
| `suggested_direct_hospital_sooner` | Suggested crashes where Direct reaches a hospital sooner than Meet |
| `suggested_direct_before_contact` | Suggested crashes where Direct reaches a hospital even before Meet reaches a paramedic |
| `suggested_passed_or_missed` | Check 3: suggested crashes where the ambulance can no longer be at the meeting point in time |
| `passed_or_missed_still_enough_gain`, `passed_or_missed_still_some_gain` | How many of those would still be earlier than Wait by the minimum gain, or at all |
| `two_volunteers`, `two_volunteers_both_before_ambulance` | Crashes where two volunteers accepted, and those of them where both arrive before the ambulance. Not in the old files |

## Map data

Roads, hospitals and place names: © OpenStreetMap contributors, Open Database Licence (ODbL) 1.0, https://www.openstreetmap.org/copyright. Details are in [data/map/README.md](../data/map/README.md). The ambulance bases are made up.
