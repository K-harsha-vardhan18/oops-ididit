package com.emergency.dispatch.sim;

import com.emergency.dispatch.entity.enums.Tier;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The old order, which the app used before it got two searches. It must not change, or the comparison breaks. */
class OfferRoundTest {

    private static final double RESPONSE = 2;
    private static final double AMBULANCE = 20;

    private static SimVolunteer volunteer(Tier tier, boolean accepts) {
        return new SimVolunteer(null, tier, accepts);
    }

    private static final List<SimVolunteer> VOLUNTEERS = List.of(
            volunteer(Tier.HELPER, true),
            volunteer(Tier.TRANSPORTER, true),       // arrives at 32, after the ambulance
            volunteer(Tier.TRANSPORTER, false),
            volunteer(Tier.FIRST_AIDER, true),
            volunteer(Tier.TRANSPORTER, true));
    private static final double[] DRIVES = {1, 30, 10, 5, 12};

    @Test
    void transportersWhoBeatTheAmbulanceAreAskedFirst() {
        assertEquals(List.of(2, 4, 0, 3, 1), OfferRound.askingOrder(VOLUNTEERS, DRIVES, RESPONSE, AMBULANCE));
    }

    @Test
    void arrivingTogetherWithTheAmbulanceIsNotBeforeIt() {
        assertEquals(List.of(4, 0, 3, 2, 1),
                OfferRound.askingOrder(VOLUNTEERS, new double[]{1, 30, 18, 5, 12}, RESPONSE, AMBULANCE));
    }

    @Test
    void firstToAcceptIsChosenAndEarlierOffersAreCounted() {
        assertEquals(new OfferRound.Outcome(4, 1), OfferRound.run(VOLUNTEERS, DRIVES, RESPONSE, AMBULANCE));
    }

    @Test
    void nobodyAccepts() {
        List<SimVolunteer> unwilling =
                List.of(volunteer(Tier.HELPER, false), volunteer(Tier.TRANSPORTER, false));
        assertEquals(new OfferRound.Outcome(-1, 2),
                OfferRound.run(unwilling, new double[]{1, 2}, RESPONSE, AMBULANCE));
    }

    @Test
    void volunteersWithoutARoadAreAskedLast() {
        double none = Double.POSITIVE_INFINITY;
        assertEquals(List.of(4, 0, 3, 1, 2),
                OfferRound.askingOrder(VOLUNTEERS, new double[]{1, none, none, 5, 12}, RESPONSE, AMBULANCE));
    }
}
