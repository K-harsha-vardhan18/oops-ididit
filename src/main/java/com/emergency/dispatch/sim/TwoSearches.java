package com.emergency.dispatch.sim;

import com.emergency.dispatch.entity.enums.Tier;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * Asks for the nearest volunteer and for a driver side by side: section 3 of docs/INTERFACES.md. Copies what
 * DispatchService and DispatchTriggers do when nobody rejects, so every "no" is an offer that runs out.
 * TwoSearchesMatchAppTest compares the two. Asking again is left out: a "no" here stays a "no".
 */
final class TwoSearches {

    private static final int NOBODY = -1;

    /**
     * @param nearest      index of the volunteer who accepted as nearest, or -1. The same as driver if one person is both
     * @param nearestAfter offer times that passed before they accepted
     * @param driver       index of the volunteer who accepted as driver, or -1
     * @param driverAfter  offer times that passed before they accepted
     * @param unanswered   offers that ran out, in both searches together
     */
    record Outcome(int nearest, int nearestAfter, int driver, int driverAfter, int unanswered) {
    }

    private final List<SimVolunteer> volunteers;
    private final double[] drives;
    private final List<Integer> byDrive;
    private final Set<Integer> canDrive = new HashSet<>();
    private final Set<Integer> asked = new HashSet<>();

    private int waitingNearest = NOBODY;
    private int waitingDriver = NOBODY;
    private int nearest = NOBODY;
    private int driver = NOBODY;

    private TwoSearches(List<SimVolunteer> volunteers, double[] drives, double responseDelay,
                        double ambulanceArrival) {
        this.volunteers = volunteers;
        this.drives = drives;
        this.byDrive = IntStream.range(0, volunteers.size()).boxed()
                .sorted(Comparator.comparing((Integer i) -> drives[i]).thenComparing(i -> i)).toList();
        byDrive.stream().filter(i -> volunteers.get(i).tier() == Tier.TRANSPORTER
                && responseDelay + drives[i] < ambulanceArrival).forEach(canDrive::add);
    }

    /** @param drives minutes from each volunteer to the crash; infinity if there is no road */
    static Outcome run(List<SimVolunteer> volunteers, double[] drives, double responseDelay, double ambulanceArrival) {
        return new TwoSearches(volunteers, drives, responseDelay, ambulanceArrival).run();
    }

    private Outcome run() {
        int nearestAfter = 0;
        int driverAfter = 0;
        int unanswered = 0;
        searchBoth();
        for (int offerTimes = 0; waitingNearest != NOBODY || waitingDriver != NOBODY; offerTimes++) {
            // Whoever accepts does so at once. The nearest one is asked first, so they also answer first.
            if (accepts(waitingNearest)) {
                nearest = waitingNearest;
                nearestAfter = offerTimes;
                if (canDrive.contains(nearest)) {
                    driver = nearest;
                    driverAfter = offerTimes;
                    waitingDriver = NOBODY; // withdrawn
                }
                waitingNearest = NOBODY;
            }
            if (accepts(waitingDriver)) {
                driver = waitingDriver;
                driverAfter = offerTimes;
                waitingDriver = NOBODY;
                if (waitingNearest != NOBODY && drives[waitingNearest] >= drives[driver]) {
                    waitingNearest = NOBODY; // withdrawn
                }
            }

            // The others run out, the nearest one first. The app looks for the next volunteer after each one.
            boolean shared = waitingNearest == waitingDriver;
            if (waitingNearest != NOBODY) {
                unanswered++;
                waitingNearest = NOBODY;
                waitingDriver = shared ? NOBODY : waitingDriver;
                int stillWaiting = waitingDriver;
                searchBoth();
                if (stillWaiting != NOBODY) {
                    unanswered++;
                    waitingDriver = NOBODY;
                    searchBoth();
                }
            } else if (waitingDriver != NOBODY) {
                unanswered++;
                waitingDriver = NOBODY;
                searchBoth();
            }
        }
        return new Outcome(nearest, nearestAfter, driver, driverAfter, unanswered);
    }

    private boolean accepts(int volunteer) {
        return volunteer != NOBODY && volunteers.get(volunteer).accepts();
    }

    private void searchBoth() {
        int nextNearest = nearest == NOBODY && waitingNearest == NOBODY ? nextNearest() : NOBODY;
        if (nextNearest != NOBODY) {
            boolean driverIsOpen = driver == NOBODY && waitingDriver == NOBODY;
            waitingNearest = nextNearest;
            if (driverIsOpen && nextDriver() == nextNearest) {
                waitingDriver = nextNearest; // one offer that counts for both
            }
            asked.add(nextNearest);
        }
        int nextDriver = driver == NOBODY && waitingDriver == NOBODY ? nextDriver() : NOBODY;
        if (nextDriver != NOBODY) {
            waitingDriver = nextDriver;
            asked.add(nextDriver);
        }
    }

    /** Anyone. Once there is a driver, only somebody who would arrive sooner. */
    private int nextNearest() {
        return byDrive.stream().filter(i -> !asked.contains(i))
                .filter(i -> driver == NOBODY || drives[i] < drives[driver])
                .findFirst().orElse(NOBODY);
    }

    /** Only transporters who would arrive before the ambulance. */
    private int nextDriver() {
        return byDrive.stream().filter(i -> !asked.contains(i) && canDrive.contains(i))
                .findFirst().orElse(NOBODY);
    }
}
