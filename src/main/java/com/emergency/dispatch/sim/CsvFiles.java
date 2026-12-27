package com.emergency.dispatch.sim;

import com.emergency.dispatch.routing.GeoPoint;
import com.emergency.dispatch.routing.NotSuggestedReason;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Writes main.csv and summary.csv. The columns are explained in results/README.md. */
final class CsvFiles {

    private CsvFiles() {
    }

    /** The second volunteer's columns are only in the new files. The old ones keep the columns they always had. */
    static String crashes(List<CrashResult> results, AskingOrder order) {
        boolean two = order == AskingOrder.TWO_SEARCHES;
        StringBuilder csv = new StringBuilder();
        List<String> header = new ArrayList<>(List.of("crash", "latitude", "longitude", "road_class", "road_ref",
                "left_out_reason", "ambulance_base", "offers_unanswered", "volunteer_tier",
                "volunteer_arrival_min", "ambulance_arrival_min", "group", "rules_failed"));
        for (Option option : Option.values()) {
            for (String measure : List.of("first_helper", "contact", "hospital")) {
                header.add(option.key + "_" + measure + "_min");
            }
        }
        header.addAll(List.of("meeting_point", "meeting_latitude", "meeting_longitude",
                "ambulance_passed_or_missed", "contact_from_real_position_min"));
        if (two) {
            header.addAll(List.of("second_volunteer_tier", "second_volunteer_arrival_min"));
        }
        addRow(csv, header);
        for (CrashResult result : results) {
            List<String> row = crash(result);
            if (two) {
                row.addAll(List.of(text(result.otherTier()), minutes(result.otherArrival())));
            }
            addRow(csv, row);
        }
        return csv.toString();
    }

    private static List<String> crash(CrashResult result) {
        Crash crash = result.crash();
        boolean counted = result.leftOut() == null;
        List<String> row = new ArrayList<>(List.of(String.valueOf(crash.number()), latitude(crash.place()),
                longitude(crash.place()), crash.roadClass(), text(crash.roadRef()), text(result.leftOut()),
                text(result.base()), counted ? String.valueOf(result.unanswered()) : "", text(result.tier()),
                minutes(result.volunteerArrival()), minutes(result.ambulanceArrival()), text(result.group()),
                result.reasons().stream().map(NotSuggestedReason::name).collect(Collectors.joining(" "))));
        for (Option option : Option.values()) {
            Times times = option.times.apply(result);
            row.addAll(times == null ? List.of("", "", "")
                    : List.of(minutes(times.firstHelper()), minutes(times.contact()), minutes(times.hospital())));
        }
        if (counted && result.suggested()) {
            GeoPoint point = result.meetingPoint().location();
            row.addAll(List.of(result.meetingPoint().label(), latitude(point), longitude(point),
                    result.meetingCheck().passedOrMissed() ? "yes" : "no",
                    minutes(result.meetingCheck().realContact())));
        } else {
            row.addAll(List.of("", "", "", "", ""));
        }
        return row;
    }

    static String summary(SimReport report) {
        StringBuilder csv = new StringBuilder();
        List<String> header = new ArrayList<>(List.of("run", "change", "volunteers", "extra_ambulance_delay_min",
                "crashes_counted", "crashes_left_out"));
        for (Option option : Option.values()) {
            for (String measure : List.of("first_helper", "contact", "hospital")) {
                header.add(option.key + "_" + measure + "_median_min");
                header.add(option.key + "_" + measure + "_p90_min");
            }
        }
        Arrays.stream(Group.values()).forEach(group -> header.add(group.name().toLowerCase(Locale.ROOT)));
        header.addAll(List.of("suggested_contact_saved_median_min", "suggested_contact_saved_p90_min",
                "suggested_hospital_saved_median_min", "suggested_hospital_saved_p90_min",
                "suggested_direct_hospital_sooner", "suggested_direct_before_contact",
                "suggested_passed_or_missed",
                "passed_or_missed_still_enough_gain", "passed_or_missed_still_some_gain"));
        boolean two = report.main().scenario().order() == AskingOrder.TWO_SEARCHES;
        if (two) {
            header.addAll(List.of("two_volunteers", "two_volunteers_both_before_ambulance"));
        }
        addRow(csv, header);
        Stream.concat(report.scenarios().stream(), report.checks().stream()).forEach(summary -> {
            List<String> row = summary(summary);
            if (two) {
                row.addAll(List.of(String.valueOf(summary.twoVolunteers()),
                        String.valueOf(summary.bothBeforeAmbulance())));
            }
            addRow(csv, row);
        });
        return csv.toString();
    }

    private static List<String> summary(Summary summary) {
        List<String> row = new ArrayList<>(List.of(summary.name(), summary.change(),
                String.valueOf(summary.scenario().volunteers()), String.valueOf(summary.scenario().extraDelay()),
                String.valueOf(summary.counted()), String.valueOf(summary.leftOutTotal())));
        summary.options().values().forEach(stats -> {
            addPercentiles(row, stats.firstHelper());
            addPercentiles(row, stats.contact());
            addPercentiles(row, stats.hospital());
        });
        summary.groups().values().forEach(count -> row.add(String.valueOf(count)));
        addPercentiles(row, summary.contactSaved());
        addPercentiles(row, summary.hospitalSaved());
        row.addAll(List.of(String.valueOf(summary.directSooner()),
                String.valueOf(summary.directBeforeContact()), String.valueOf(summary.passedOrMissed()),
                String.valueOf(summary.stillEnoughGain()), String.valueOf(summary.stillSomeGain())));
        return row;
    }

    private static void addPercentiles(List<String> row, Percentiles percentiles) {
        row.add(minutes(percentiles.median()));
        row.add(minutes(percentiles.p90()));
    }

    private static String minutes(Double value) {
        return value == null || value.isNaN() ? "" : SimReport.number(value, 2);
    }

    private static String latitude(GeoPoint point) {
        return SimReport.number(point.latitude(), 6);
    }

    private static String longitude(GeoPoint point) {
        return SimReport.number(point.longitude(), 6);
    }

    private static String text(Object value) {
        return value == null ? "" : value.toString();
    }

    private static void addRow(StringBuilder csv, List<String> values) {
        csv.append(values.stream()
                .map(value -> value.contains(",") ? '"' + value.replace("\"", "\"\"") + '"' : value)
                .collect(Collectors.joining(","))).append('\n');
    }
}
