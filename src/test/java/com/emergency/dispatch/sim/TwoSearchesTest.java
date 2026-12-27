package com.emergency.dispatch.sim;

import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.sim.TwoSearches.Outcome;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Cases worked out by hand. The ambulance arrives at 20, a volunteer 2 minutes plus their drive after the report. */
class TwoSearchesTest {

    private static SimVolunteer helper(boolean accepts) {
        return new SimVolunteer(null, Tier.HELPER, accepts);
    }

    private static SimVolunteer driver(boolean accepts) {
        return new SimVolunteer(null, Tier.TRANSPORTER, accepts);
    }

    private static Outcome run(List<SimVolunteer> volunteers, double... drives) {
        return TwoSearches.run(volunteers, drives, 2, 20);
    }

    @Test
    void bothAreAskedTogether() {
        assertEquals(new Outcome(0, 0, 1, 0, 0), run(List.of(helper(true), driver(true)), 1, 10));
    }

    @Test
    void oneSearchDoesNotWaitForTheOther() {
        // The driver accepts at once. The nearest search needs two more offers.
        assertEquals(new Outcome(2, 2, 3, 0, 2),
                run(List.of(helper(false), helper(false), helper(true), driver(true)), 1, 2, 3, 10));
    }

    @Test
    void oneDriverWhoIsNearestFillsBoth() {
        assertEquals(new Outcome(0, 0, 0, 0, 0), run(List.of(driver(true), helper(true), driver(true)), 1, 2, 3));
    }

    @Test
    void onceThereIsADriver_onlySomebodySoonerIsAsked() {
        assertEquals(new Outcome(-1, 0, 1, 0, 1), run(List.of(helper(false), driver(true), helper(true)), 1, 5, 6));
    }

    @Test
    void aTransporterWhoArrivesAfterTheAmbulanceCanOnlyBeTheNearest() {
        assertEquals(new Outcome(0, 0, -1, 0, 0), run(List.of(driver(true)), 18));
        assertEquals(new Outcome(0, 0, 0, 0, 0), run(List.of(driver(true)), 17.9));
    }

    @Test
    void nobodyAccepts() {
        assertEquals(new Outcome(-1, 0, -1, 0, 3), run(List.of(helper(false), driver(false), driver(false)), 1, 2, 30));
    }

    @Test
    void volunteersWithoutARoadAreAskedLastAndNeverToDrive() {
        assertEquals(new Outcome(1, 1, -1, 0, 1),
                run(List.of(helper(false), driver(true)), 5, Double.POSITIVE_INFINITY));
    }
}
