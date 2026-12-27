package com.emergency.dispatch.sim;

import com.emergency.dispatch.entity.enums.Tier;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/**
 * The old order: offers a crash to one volunteer after another. The app asked like this before it got two searches.
 * Kept unchanged, so that the old results can be compared with the new ones.
 */
final class OfferRound {

    /**
     * @param volunteer    index of the volunteer who accepted, or -1 if nobody did
     * @param unanswered   offers that ran out first. Each one costs the full offer time
     */
    record Outcome(int volunteer, int unanswered) {
    }

    private OfferRound() {
    }

    /**
     * Transporters who beat the ambulance first, then everyone else, each by driving time.
     *
     * @param drives minutes from each volunteer to the crash; infinity if there is no road
     */
    static Outcome run(List<SimVolunteer> volunteers, double[] drives, double responseDelay, double ambulanceArrival) {
        List<Integer> order = askingOrder(volunteers, drives, responseDelay, ambulanceArrival);
        for (int asked = 0; asked < order.size(); asked++) {
            if (volunteers.get(order.get(asked)).accepts()) {
                return new Outcome(order.get(asked), asked);
            }
        }
        return new Outcome(-1, order.size());
    }

    static List<Integer> askingOrder(List<SimVolunteer> volunteers, double[] drives, double responseDelay,
                                     double ambulanceArrival) {
        return IntStream.range(0, volunteers.size()).boxed()
                .sorted(Comparator
                        .comparing((Integer i) -> !(volunteers.get(i).tier() == Tier.TRANSPORTER
                                && responseDelay + drives[i] < ambulanceArrival))
                        .thenComparing(i -> drives[i])
                        .thenComparing(i -> i))
                .toList();
    }
}
