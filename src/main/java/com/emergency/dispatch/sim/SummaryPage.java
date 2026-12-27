package com.emergency.dispatch.sim;

import com.emergency.dispatch.routing.CareTimings;
import com.emergency.dispatch.routing.NotSuggestedReason;
import com.emergency.dispatch.routing.VehicleType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import static com.emergency.dispatch.sim.SimReport.minutes;
import static com.emergency.dispatch.sim.SimReport.percent;

/** Writes summary.md. Every number, and every sentence that depends on one, comes from the run. */
final class SummaryPage {

    /** A smaller change of the median than this is called "hardly moves". */
    private static final double SMALL_CHANGE = 1;

    private final StringBuilder page = new StringBuilder();
    private final SimReport report;
    private final Summary main;
    /** The same run with the old asking order, or null on the old order's own page. */
    private final SimReport old;

    private SummaryPage(SimReport report, SimReport old) {
        this.report = report;
        this.old = old;
        this.main = report.main();
    }

    /** @param old the same run with the old asking order, or null to write the old order's own page */
    static String write(SimReport report, SimReport old) {
        SummaryPage page = new SummaryPage(report, old);
        page.headline();
        page.mainTable();
        if (old != null) {
            page.oldAndNew();
        }
        page.whereItHelped();
        page.whereSuggested();
        page.scenarios();
        page.checks();
        page.assumptions();
        page.limits();
        return page.page.toString();
    }

    private void headline() {
        line(old != null ? "# Simulation results" : "# Simulation results: old order, one volunteer at a time");
        line("");
        line("**Everything on this page is simulated.** The crashes, volunteers and ambulance bases are made up. "
                + "Speeds and delays are assumptions, not measurements. Nothing here was measured on a real road.");
        line("");
        line("Written by the simulator. Do not edit by hand. How to run it: [README.md](%sREADME.md).", up());
        line("");
        if (old == null) {
            line("**These are not the current results.** The app asked one volunteer at a time until 28 December 2026. "
                    + "They are kept to compare with [the new ones](../summary.md).");
        } else {
            line("Volunteers are asked as the app does it now: the nearest one, and the nearest who can drive the "
                    + "victim, at the same time. The results with the old order, one volunteer at a time, are in "
                    + "[%s](%ssummary.md).", AskingOrder.ONE_AT_A_TIME.folder, AskingOrder.ONE_AT_A_TIME.folder);
        }
        line("");
        line("## Main result");
        line("");
        line("%,d crashes, %d volunteers in the area, %s. This scenario was chosen as the main result before the "
                        + "first run.", main.counted(), main.scenario().volunteers(), delay(main.scenario()));
        line("");
        Percentiles wait = main.options().get(Option.WAIT).contact();
        Percentiles meet = main.options().get(Option.MEET).contact();
        line("- **Meet was suggested in %s of the crashes** (%,d of %,d). In all others it counts as Wait.",
                percent(main.suggested(), main.counted()), main.suggested(), main.counted());
        line("- **Median time to paramedic contact over all crashes:** %s minutes with Wait, %s with Meet. %s",
                minutes(wait.median()), minutes(meet.median()), medianComment(wait.median() - meet.median()));
        line("- **90th percentile:** %s minutes with Wait, %s with Meet.", minutes(wait.p90()), minutes(meet.p90()));
        if (main.suggested() > 0) {
            line("- **Only where Meet was suggested:** paramedic contact came %s minutes earlier than Wait (median).",
                    minutes(main.contactSaved().median()));
            line("- **Direct compared with Meet:** in %s of the crashes where Meet was suggested (%,d of %,d), the "
                            + "volunteer driving straight to a hospital would have got there sooner than Meet. In "
                            + "%,d of the %,d (%s) even before Meet reached a paramedic.",
                    percent(main.directSooner(), main.suggested()), main.directSooner(), main.suggested(),
                    main.directBeforeContact(), main.suggested(), percent(main.directBeforeContact(), main.suggested()));
        }
        line("- **First helper at the crash:** median %s minutes with volunteers, %s with the ambulance alone. This "
                        + "comes from sending volunteers at all, not from Meet.",
                minutes(main.options().get(Option.WAIT).firstHelper().median()),
                minutes(main.options().get(Option.AMBULANCE_ALONE).firstHelper().median()));
        line("");
        line("![Simulated minutes to first helper, paramedic contact and hospital](chart.svg)");
        line("");
    }

    private String medianComment(double change) {
        String share = percent(main.suggested(), main.counted());
        if (change < SMALL_CHANGE && 2 * main.suggested() < main.counted()) {
            return "The median hardly moves, because Meet is suggested in only " + share + " of the crashes.";
        }
        if (change < SMALL_CHANGE) {
            return "The median hardly moves, although Meet is suggested in " + share + " of the crashes.";
        }
        return "That is " + minutes(change) + " minutes earlier.";
    }

    private void mainTable() {
        line("Minutes after the crash was reported, over all %,d crashes:", main.counted());
        line("");
        line("| | First helper, median | First helper, 90th pct. | Paramedic contact, median "
                + "| Paramedic contact, 90th pct. | Hospital, median | Hospital, 90th pct. |");
        line("|---|---:|---:|---:|---:|---:|---:|");
        main.options().forEach((option, stats) -> line("| %s | %s | %s | %s | %s | %s | %s |", option.label,
                minutes(stats.firstHelper().median()), minutes(stats.firstHelper().p90()),
                minutes(stats.contact().median()), minutes(stats.contact().p90()),
                minutes(stats.hospital().median()), minutes(stats.hospital().p90())));
        line("");
        line("- **Wait:** the ambulance drives to the crash. A volunteer may arrive first and stay with the victim.");
        if (old != null) {
            line("- **First helper:** whoever arrives first. Meet and Direct use the times of the driver.");
        }
        line("- **Meet:** follows the app's suggestion rule. Where Meet is not suggested, it counts as Wait.");
        line("- **Direct:** a transporter drives the victim to hospital. If no transporter accepted, it counts as "
                + "Wait. If one accepted, it counts even when they arrive after the ambulance. It never meets a paramedic on the way, so contact is the arrival at hospital. "
                + "It is a comparison only: the app never gives it as an instruction.");
        line("- **Ambulance alone:** no volunteer at all. Contact and hospital are the same as Wait, because in Wait "
                + "the volunteer does not drive the victim.");
        line("- **Percentiles:** half of the crashes are at or below the median, and 9 in 10 at or below the 90th "
                + "percentile. Values between two crashes are interpolated in a straight line "
                + "(the same method as PERCENTILE.INC in Excel).");
        line("");
        if (main.leftOut().isEmpty()) {
            line("No crash was left out: every one had a road route from an ambulance base and to a hospital.");
        } else {
            line("Crashes left out of every number above: %s.", main.leftOut().entrySet().stream()
                    .map(entry -> entry.getValue() + " with " + entry.getKey()).collect(Collectors.joining(", ")));
        }
        line("");
    }

    private void oldAndNew() {
        line("## Old and new order");
        line("");
        line("Both orders ran on the same crashes, volunteers and random draws. Only the order of asking differs.");
        line("");
        line("| Main result | Old: one at a time | New: nearest and driver |");
        line("|---|---:|---:|");
        Summary before = old.main();
        compared("First helper, median minutes", minutes(helper(before).median()), minutes(helper(main).median()));
        compared("First helper, 90th percentile", minutes(helper(before).p90()), minutes(helper(main).p90()));
        compared("Someone who can drive the victim arrives before the ambulance",
                percent(before.driverFirst(), before.counted()), percent(main.driverFirst(), main.counted()));
        compared("Any volunteer arrives before the ambulance",
                percent(anyFirst(before), before.counted()), percent(anyFirst(main), main.counted()));
        compared("Two volunteers accepted",
                percent(before.twoVolunteers(), before.counted()), percent(main.twoVolunteers(), main.counted()));
        compared("Two volunteers accepted, and both arrive before the ambulance",
                percent(before.bothBeforeAmbulance(), before.counted()),
                percent(main.bothBeforeAmbulance(), main.counted()));
        compared("Meet suggested", percent(before.suggested(), before.counted()),
                percent(main.suggested(), main.counted()));
        for (Option option : List.of(Option.WAIT, Option.MEET, Option.DIRECT)) {
            compared("Paramedic contact with " + option.label + ", median minutes",
                    minutes(before.options().get(option).contact().median()),
                    minutes(main.options().get(option).contact().median()));
            compared("Hospital with " + option.label + ", median minutes",
                    minutes(before.options().get(option).hospital().median()),
                    minutes(main.options().get(option).hospital().median()));
        }
        line("");
        line("In all 9 scenarios:");
        line("");
        line("| Scenario | First helper, median, old | First helper, median, new | First helper, 90th pct., old "
                + "| First helper, 90th pct., new | Driver before the ambulance, old "
                + "| Driver before the ambulance, new | Two volunteers accepted, new |");
        line("|---|---:|---:|---:|---:|---:|---:|---:|");
        for (int i = 0; i < report.scenarios().size(); i++) {
            Summary was = old.scenarios().get(i);
            Summary is = report.scenarios().get(i);
            line("| %s | %s | %s | %s | %s | %s | %s | %s |", name(is), minutes(helper(was).median()),
                    minutes(helper(is).median()), minutes(helper(was).p90()), minutes(helper(is).p90()),
                    percent(was.driverFirst(), was.counted()), percent(is.driverFirst(), is.counted()),
                    percent(is.twoVolunteers(), is.counted()));
        }
        line("");
    }

    private void compared(String what, String before, String now) {
        line("| %s | %s | %s |", what, before, now);
    }

    private static Percentiles helper(Summary summary) {
        return summary.options().get(Option.WAIT).firstHelper();
    }

    private static int anyFirst(Summary summary) {
        return summary.counted() - summary.groups().get(Group.NO_VOLUNTEER_COULD_HELP);
    }

    private void whereItHelped() {
        line("## Where Meet helped, and where it did not");
        line("");
        line("Every crash of the main result is in exactly one row.");
        line("");
        line("| What happened | Crashes | Share |");
        line("|---|---:|---:|");
        group(Group.MEET_SUGGESTED, "Meet was suggested");
        group(Group.MEET_NO_BETTER, "Meet was no better: a transporter would arrive before the ambulance, "
                + "but the rule did not suggest Meet");
        group(Group.VOLUNTEER_MAY_NOT_DRIVE, "Meet was not possible: a helper or first aider would arrive before "
                + "the ambulance, but may not drive the victim" + (old == null ? "" : ", and no transporter would"));
        group(Group.NO_VOLUNTEER_COULD_HELP, "No volunteer could help: nobody accepted, or "
                + (old == null ? "the one" : "everyone") + " who accepted would arrive after the ambulance");
        line("");
        int noBetter = main.groups().get(Group.MEET_NO_BETTER);
        if (noBetter > 0) {
            line("Rules that failed in the %,d crashes where Meet was no better (one crash can fail several):", noBetter);
            line("");
            main.noBetterReasons().forEach((reason, count) ->
                    line("- %s: %,d (%s)", reasonText(reason), count, percent(count, noBetter)));
            line("");
        }
    }

    private void group(Group group, String words) {
        int count = main.groups().get(group);
        line("| %s | %,d | %s |", words, count, percent(count, main.counted()));
    }

    private String reasonText(NotSuggestedReason reason) {
        return switch (reason) {
            case GAIN_TOO_SMALL -> "Paramedic contact would be less than "
                    + plain(report.timings().minContactGain()) + " minutes earlier, or not earlier at all";
            case HOSPITAL_LATER -> "Hospital arrival would be later than with Wait";
            case NO_ROUTE -> "No junction to meet at on the way";
            default -> reason.name();
        };
    }

    private void whereSuggested() {
        line("## Only the crashes where Meet was suggested");
        line("");
        if (main.suggested() == 0) {
            line("There were none.");
            line("");
            return;
        }
        line("These %,d crashes were picked by the rule because Meet looks better there. "
                + "This table does not describe a typical crash.", main.suggested());
        line("");
        line("| Minutes saved against Wait | Median | 90th pct. (1 in 10 saves more) |");
        line("|---|---:|---:|");
        line("| To paramedic contact | %s | %s |", minutes(main.contactSaved().median()),
                minutes(main.contactSaved().p90()));
        line("| To hospital | %s | %s |", minutes(main.hospitalSaved().median()), minutes(main.hospitalSaved().p90()));
        line("");
        line("Direct would have reached a hospital sooner than Meet in %,d of them (%s), and in %,d (%s) even before "
                        + "Meet reached a paramedic. Every made-up ambulance base is beside a hospital, so the road "
                        + "towards the ambulance is often also the road towards a hospital, and Direct saves the transfer.",
                main.directSooner(), percent(main.directSooner(), main.suggested()),
                main.directBeforeContact(), percent(main.directBeforeContact(), main.suggested()));
        line("");
    }

    private void scenarios() {
        line("## All 9 scenarios");
        line("");
        line("The same crashes and the same random draws are used in every row. A lower density uses the first "
                + "volunteers of the higher one. Times are minutes to paramedic contact.");
        line("");
        scenarioHeader("Scenario");
        report.scenarios().forEach(summary -> scenarioRow(summary, name(summary)));
        line("");
        line("Minutes to first helper and to hospital are in [summary.csv](summary.csv).");
        line("");
    }

    private String name(Summary summary) {
        return String.format(Locale.ROOT, "%d volunteers, %s%s", summary.scenario().volunteers(),
                delay(summary.scenario()), summary == main ? " (**main**)" : "");
    }

    /** From the page's own folder to results/. */
    private String up() {
        return old == null ? "../" : "";
    }

    private void scenarioHeader(String first) {
        line("| %s | Meet suggested | Meet no better | Volunteer may not drive | No volunteer could help "
                + "| Wait, median | Meet, median | Wait, 90th pct. | Meet, 90th pct. "
                + "| Saved where suggested, median | Direct at hospital sooner, where suggested |", first);
        line("|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|");
    }

    private void scenarioRow(Summary summary, String name) {
        Percentiles wait = summary.options().get(Option.WAIT).contact();
        Percentiles meet = summary.options().get(Option.MEET).contact();
        line("| %s | %s | %s | %s | %s | %s | %s | %s | %s | %s | %s |", name,
                share(summary, Group.MEET_SUGGESTED), share(summary, Group.MEET_NO_BETTER),
                share(summary, Group.VOLUNTEER_MAY_NOT_DRIVE), share(summary, Group.NO_VOLUNTEER_COULD_HELP),
                minutes(wait.median()), minutes(meet.median()), minutes(wait.p90()), minutes(meet.p90()),
                minutes(summary.contactSaved().median()), percent(summary.directSooner(), summary.suggested()));
    }

    private static String share(Summary summary, Group group) {
        return percent(summary.groups().get(group), summary.counted());
    }

    private void checks() {
        line("## Checks on the main result");
        line("");
        line("Checks 1 and 2 repeat the main result with one thing changed. Times are minutes to paramedic contact.");
        line("");
        scenarioHeader("Run");
        scenarioRow(main, "Main result");
        scenarioRow(report.checks().get(0), "Check 1: NH55 can be crossed at every junction");
        scenarioRow(report.checks().get(1), "Check 2: all speeds 20% lower");
        line("");
        line("**Check 1.** Almost all of NH55 is mapped as two one-way carriageways with few links between them, so "
                        + "vehicles may have to make long detours. For this check, %d short links were added: one from every "
                        + "junction on one carriageway that had no link to the other.", report.addedLinks());
        line("");
        line("**Check 2.** Both vehicles are slowed down by the same share, on and off the road. "
                + "The delays in minutes stay the same.");
        line("");
        line("**Check 3: can the ambulance still get to the meeting point?** The calculation assumes that it heads "
                + "there from the start. In real life it drives towards the crash until the dispatcher decides. "
                + "Of the %,d crashes where Meet was suggested, by the time of the decision the ambulance had passed "
                + "the meeting point, or taken a road that does not lead there in time, in **%,d (%s)**.",
                main.suggested(), main.passedOrMissed(), percent(main.passedOrMissed(), main.suggested()));
        if (main.passedOrMissed() > 0) {
            line("");
            line("If the ambulance then went to the same meeting point from where it was, contact would still be at "
                            + "least %s minutes earlier than Wait in %,d of these %,d, and earlier at all in %,d. The "
                            + "results above do not correct for this, so they can be too good for these crashes.",
                    plain(report.timings().minContactGain()), main.stillEnoughGain(), main.passedOrMissed(),
                    main.stillSomeGain());
        }
        line("");
    }

    private void assumptions() {
        SimSettings settings = report.settings();
        CareTimings timings = report.timings();
        line("## Assumptions");
        line("");
        line("The settings in the first table were fixed in section 12 of "
                + "[docs/INTERFACES.md](%s../docs/INTERFACES.md) before the first run. None are measurements.%s", up(),
                old == null ? "" : " Later, only the order of asking changed, to follow the app.");
        line("");
        line("| Setting | Value |");
        line("|---|---|");
        line("| Random seed | %d |", settings.seed());
        line("| Crash points | %,d, spread evenly over %s km of mapped roads. Residential roads are left out |",
                settings.crashes(), minutes(report.crashRoadKm()));
        line("| Volunteers in the area | %s, at random points on all %s km of mapped roads. New positions are drawn "
                + "for every crash |", list(settings.volunteerCounts()), minutes(report.allRoadKm()));
        line("| Type of each volunteer | %s helper, %s first aider, %s transporter. Only transporters may drive a "
                        + "victim |", share(settings.helperShare()), share(settings.firstAiderShare()),
                share(settings.transporterShare()));
        line("| Chance that a volunteer accepts an offer | %s |", share(settings.acceptChance()));
        line("| Cost of each offer that is not accepted | %s minutes%s |", plain(report.offerMinutes()),
                old == null ? "" : ", only in the search that made it");
        line("| Extra ambulance delay | %s minutes |", list(settings.extraDelays()));
        line("");
        line("The app's own settings, from `application.yml`:");
        line("");
        line("| Setting | Minutes |");
        line("|---|---:|");
        line("| From the report until the ambulance starts driving | %s |", plain(timings.dispatchDelay()));
        line("| From the report until the volunteer starts driving, before unanswered offers are added | %s |",
                plain(timings.volunteerResponseDelay()));
        line("| From the volunteer's arrival until the dispatcher's instruction | %s |", plain(timings.decisionDelay()));
        line("| Getting the victim into a vehicle | %s |", plain(timings.loading()));
        line("| Moving the victim from the volunteer's vehicle to the ambulance | %s |", plain(timings.transfer()));
        line("| Smallest gain in paramedic contact for which Meet is suggested | %s |", plain(timings.minContactGain()));
        line("");
        line("The app's own speeds, from `travel-speeds.yml`:");
        line("");
        line("| Road class | km/h |");
        line("|---|---:|");
        report.speeds().speeds().entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .forEach(entry -> line("| %s | %s |", entry.getKey(), plain(entry.getValue())));
        line("| Straight line between a place and the nearest road | %s |", plain(report.speeds().offRoadSpeed()));
        line("");
        line("The ambulance drives at %s times these speeds and the volunteer at %s times.",
                plain(report.speeds().vehicleFactor().get(VehicleType.AMBULANCE)),
                plain(report.speeds().vehicleFactor().get(VehicleType.VOLUNTEER)));
        line("");
    }

    private void limits() {
        line("## What this does not show");
        line("");
        List<String> limits = new ArrayList<>(List.of(
                "**Nothing about survival or injuries.** Only times are compared. Moving an injured person can cause "
                        + "harm, and that is not counted here.",
                "**Meet cannot look worse than Wait here.** It is counted only when the calculation says it is better, "
                        + "and the simulator lets every drive take exactly the calculated time. Real drives will not.",
                "**Crash places are not real.** They are spread evenly by road length, not by where crashes happen. "
                        + "On NH55 both carriageways count, so it gets about twice the crashes of a single road.",
                "**Every ambulance is free and at its base.** A busy ambulance is only covered by the extra-delay "
                        + "scenarios. The bases are made up.",
                "**The victim's condition is ignored.** In the app, a trapped victim or a dispatcher's decision can "
                        + "rule Meet out, so it would be used less often than here.",
                "**Only this area.** Roads, bases and hospitals outside the map are ignored, and some village roads "
                        + "may be missing."));
        if (old != null) {
            limits.add("**Asking again is not simulated.** In the app, volunteers who do not answer are asked again "
                    + "after 2 minutes. Here a volunteer's yes or no is fixed, so asking twice would change nothing.");
        }
        limits.forEach(limit -> line("- %s", limit));
        line("");
        line("Road, hospital and place data © OpenStreetMap contributors, Open Database Licence (ODbL) 1.0, "
                + "https://www.openstreetmap.org/copyright.");
    }

    private static String delay(Scenario scenario) {
        return scenario.extraDelay() == 0 ? "no extra ambulance delay"
                : "ambulance " + scenario.extraDelay() + " minutes later";
    }

    private static String list(List<Integer> values) {
        return values.stream().map(String::valueOf).collect(Collectors.joining(", "));
    }

    private static String share(double share) {
        return Math.round(share * 100) + "%";
    }

    /** A setting without unnecessary zeros. */
    private static String plain(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    private void line(String format, Object... values) {
        page.append(values.length == 0 ? format : String.format(Locale.ROOT, format, values)).append('\n');
    }
}
