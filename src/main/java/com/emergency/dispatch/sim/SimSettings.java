package com.emergency.dispatch.sim;

import java.util.List;

/**
 * Simulator settings. All are ASSUMPTIONS, fixed in section 12 of docs/INTERFACES.md before the first run.
 *
 * @param volunteerCounts      volunteers in the area, smallest first
 * @param extraDelays          minutes added to the normal dispatch delay
 * @param mainVolunteers       volunteers in the main result
 * @param mainExtraDelay       extra delay in the main result
 * @param helperShare          share of volunteers who are helpers
 * @param firstAiderShare      share who are first aiders; the rest are transporters
 * @param acceptChance         chance that a volunteer accepts an offer
 */
record SimSettings(long seed,
                   int crashes,
                   List<Integer> volunteerCounts,
                   List<Integer> extraDelays,
                   int mainVolunteers,
                   int mainExtraDelay,
                   double helperShare,
                   double firstAiderShare,
                   double acceptChance) {

    static final SimSettings FIXED =
            new SimSettings(2027, 2000, List.of(25, 75, 225), List.of(0, 10, 20), 75, 0, 0.50, 0.25, 0.50);

    double transporterShare() {
        return 1 - helperShare - firstAiderShare;
    }

    int mostVolunteers() {
        return volunteerCounts.stream().mapToInt(Integer::intValue).max().orElseThrow();
    }
}
