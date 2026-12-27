package com.emergency.dispatch.sim;

import com.emergency.dispatch.routing.CareTimings;
import com.emergency.dispatch.routing.TravelSpeeds;

import java.util.List;
import java.util.Locale;

/**
 * Everything the output files of one asking order are written from.
 *
 * @param mainCrashes one row per crash of the main result
 * @param scenarios   the 9 scenarios with this order, including the main result
 * @param checks      the main result again, on a changed map or with changed speeds
 * @param crashRoadKm length of the roads that crashes are spread over
 * @param addedLinks  links added across NH55 for check 1
 */
record SimReport(SimSettings settings, CareTimings timings, double offerMinutes, TravelSpeeds speeds,
                 double crashRoadKm, double allRoadKm, int addedLinks,
                 List<CrashResult> mainCrashes, Summary main, List<Summary> scenarios, List<Summary> checks) {

    /** Minutes with a fixed number of decimals, the same on every computer. */
    static String number(double value, int decimals) {
        if (Double.isNaN(value)) {
            return "n/a";
        }
        String text = String.format(Locale.ROOT, "%." + decimals + "f", value);
        return text.matches("-0\\.?0*") ? text.substring(1) : text;
    }

    static String minutes(double value) {
        return number(value, 1);
    }

    static String percent(int part, int whole) {
        return whole == 0 ? "n/a" : number(100.0 * part / whole, 1) + "%";
    }
}
