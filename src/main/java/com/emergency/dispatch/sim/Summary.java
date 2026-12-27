package com.emergency.dispatch.sim;

import com.emergency.dispatch.routing.NotSuggestedReason;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * The numbers for one run: one scenario on one map.
 *
 * @param change            what is different from the app's own map and speeds, or "none"
 * @param counted           crashes in the result
 * @param leftOut           number of crashes left out, by reason
 * @param twoVolunteers     crashes where two people accepted, one of them as driver
 * @param bothBeforeAmbulance those of them where both arrive before the ambulance
 * @param groups            number of crashes in each group. Together they make up all counted crashes
 * @param noBetterReasons   failed rules among MEET_NO_BETTER crashes. One crash can fail several
 * @param contactSaved      minutes saved against Wait, only where Meet was suggested
 * @param hospitalSaved     the same for hospital arrival
 * @param directSooner      suggested crashes where Direct reaches a hospital sooner than Meet
 * @param directBeforeContact suggested crashes where Direct reaches a hospital even before Meet reaches a paramedic
 * @param passedOrMissed    suggested crashes that fail check 3
 * @param stillEnoughGain   those of them where contact would still be earlier than Wait by the minimum gain
 * @param stillSomeGain     those of them where contact would still be earlier than Wait at all
 */
record Summary(String name, String change, Scenario scenario, int counted, Map<String, Integer> leftOut,
               int twoVolunteers, int bothBeforeAmbulance,
               Map<Option, Stats> options, Map<Group, Integer> groups, Map<NotSuggestedReason, Integer> noBetterReasons,
               Percentiles contactSaved, Percentiles hospitalSaved, int directSooner,
               int directBeforeContact, int passedOrMissed, int stillEnoughGain, int stillSomeGain) {

    record Stats(Percentiles firstHelper, Percentiles contact, Percentiles hospital) {
    }

    static Summary of(String name, String change, Scenario scenario, List<CrashResult> all, double minContactGain) {
        Map<String, Integer> leftOut = new TreeMap<>();
        all.stream().filter(result -> result.leftOut() != null)
                .forEach(result -> leftOut.merge(result.leftOut(), 1, Integer::sum));
        List<CrashResult> results = all.stream().filter(result -> result.leftOut() == null).toList();

        Map<Option, Stats> options = new EnumMap<>(Option.class);
        for (Option option : Option.values()) {
            options.put(option, new Stats(
                    percentiles(results, result -> option.times.apply(result).firstHelper()),
                    percentiles(results, result -> option.times.apply(result).contact()),
                    percentiles(results, result -> option.times.apply(result).hospital())));
        }
        Map<Group, Integer> groups = new EnumMap<>(Group.class);
        for (Group group : Group.values()) {
            groups.put(group, count(results, result -> result.group() == group));
        }
        Map<NotSuggestedReason, Integer> reasons = new EnumMap<>(NotSuggestedReason.class);
        results.stream().filter(result -> result.group() == Group.MEET_NO_BETTER)
                .flatMap(result -> result.reasons().stream())
                .forEach(reason -> reasons.merge(reason, 1, Integer::sum));

        List<CrashResult> suggested = results.stream().filter(CrashResult::suggested).toList();
        List<CrashResult> missed =
                suggested.stream().filter(result -> result.meetingCheck().passedOrMissed()).toList();
        return new Summary(name, change, scenario, results.size(), leftOut,
                count(results, CrashResult::twoVolunteers), count(results, CrashResult::bothBeforeAmbulance),
                options, groups, reasons,
                percentiles(suggested, CrashResult::contactSaved), percentiles(suggested, CrashResult::hospitalSaved),
                count(suggested, result -> result.directTimes().hospital() < result.meetTimes().hospital()),
                count(suggested, result -> result.directTimes().hospital() < result.meetTimes().contact()),
                missed.size(),
                count(missed, result -> realGain(result) >= minContactGain),
                count(missed, result -> realGain(result) > 0));
    }

    private static double realGain(CrashResult result) {
        return result.waitTimes().contact() - result.meetingCheck().realContact();
    }

    private static Percentiles percentiles(List<CrashResult> results, ToDoubleFunction<CrashResult> value) {
        return Percentiles.of(results.stream().map(value::applyAsDouble).toList());
    }

    private static int count(List<CrashResult> results, Predicate<CrashResult> condition) {
        return (int) results.stream().filter(condition).count();
    }

    /** Crashes where a transporter arrives before the ambulance. */
    int driverFirst() {
        return groups.get(Group.MEET_SUGGESTED) + groups.get(Group.MEET_NO_BETTER);
    }

    int suggested() {
        return groups.get(Group.MEET_SUGGESTED);
    }

    int leftOutTotal() {
        return leftOut.values().stream().mapToInt(Integer::intValue).sum();
    }
}
