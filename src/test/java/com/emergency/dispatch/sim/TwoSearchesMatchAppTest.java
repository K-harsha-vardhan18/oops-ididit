package com.emergency.dispatch.sim;

import com.emergency.dispatch.entity.Assignment;
import com.emergency.dispatch.entity.Volunteer;
import com.emergency.dispatch.entity.enums.AssignmentStatus;
import com.emergency.dispatch.entity.enums.SearchType;
import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.routing.GeoPoint;
import com.emergency.dispatch.routing.TravelTimeService;
import com.emergency.dispatch.routing.VehicleType;
import com.emergency.dispatch.support.IncidentTestBase;
import com.emergency.dispatch.support.TestWorld;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plays random groups of volunteers through the real app and through the simulator's copy of its rules. */
class TwoSearchesMatchAppTest extends IncidentTestBase {

    private static final int WORLDS = 60;
    private static final int VOLUNTEERS = 7;

    @Autowired private TravelTimeService travel;

    /** Who accepted for a search, and after how many offer times. */
    private record Accepted(int volunteer, long after) {
        private static final Accepted NOBODY = new Accepted(-1, 0);
    }

    @Test
    void theSimulatorChoosesTheSamePeopleAtTheSameTimeAsTheApp() throws Exception {
        double ambulance = 3 + minutes(TestWorld.NEAR_BASE.location(), VehicleType.AMBULANCE);
        Random random = new Random(2027);
        int twoPeople = 0;
        int onePersonForBoth = 0;
        for (int world = 0; world < WORLDS; world++) {
            cleanWorld();
            List<SimVolunteer> simulated = new ArrayList<>();
            List<Volunteer> real = new ArrayList<>();
            for (int i = 0; i < VOLUNTEERS; i++) {
                // Mostly transporters, some of them too far away to beat the ambulance.
                Tier tier = random.nextInt(5) < 3 ? Tier.TRANSPORTER : Tier.HELPER;
                Volunteer volunteer = volunteer(i + 1, tier, 1 + random.nextInt(300) / 10.0);
                real.add(volunteer);
                simulated.add(new SimVolunteer(new GeoPoint(volunteer.getLatitude(), volunteer.getLongitude()),
                        tier, random.nextInt(10) < 3));
            }
            double[] drives = simulated.stream()
                    .mapToDouble(volunteer -> minutes(volunteer.place(), VehicleType.VOLUNTEER)).toArray();
            TwoSearches.Outcome outcome = TwoSearches.run(simulated, drives, 2, ambulance);

            Long incident = raise().id();
            for (int offerTime = 0; offerTime <= VOLUNTEERS; offerTime++) {
                acceptWaitingOffers(incident, real, simulated);
                letOffersRunOut();
            }

            String name = "world " + world + ": " + simulated;
            assertEquals(accepted(incident, SearchType.NEAREST, real),
                    new Accepted(outcome.nearest(), outcome.nearestAfter()), name);
            assertEquals(accepted(incident, SearchType.DRIVER, real),
                    new Accepted(outcome.driver(), outcome.driverAfter()), name);
            boolean both = outcome.nearest() >= 0 && outcome.driver() >= 0;
            twoPeople += both && outcome.nearest() != outcome.driver() ? 1 : 0;
            onePersonForBoth += both && outcome.nearest() == outcome.driver() ? 1 : 0;
        }
        assertTrue(twoPeople > 5 && onePersonForBoth > 5, "both cases must be tested");
    }

    /** In the order the offers were made. Accepting one can withdraw the other. */
    private void acceptWaitingOffers(Long incident, List<Volunteer> real, List<SimVolunteer> simulated)
            throws Exception {
        for (Assignment offer : offers.findByRequestId(incident).stream()
                .sorted(Comparator.comparing(Assignment::getId)).toList()) {
            if (simulated.get(indexOf(offer, real)).accepts() && offers.findById(offer.getId()).orElseThrow()
                    .getStatus() == AssignmentStatus.ASSIGNED) {
                ok(volunteerPost(offer.getToken(), "accept", null));
            }
        }
    }

    private Accepted accepted(Long incident, SearchType search, List<Volunteer> real) {
        return offers.findByRequestId(incident).stream()
                .filter(offer -> offer.getStatus() == AssignmentStatus.ACCEPTED && offer.isFor(search))
                .map(offer -> new Accepted(indexOf(offer, real),
                        Duration.between(TestWorld.TestClock.START, offer.getAcceptedAt()).toSeconds() / 30))
                .findFirst().orElse(Accepted.NOBODY);
    }

    private static int indexOf(Assignment offer, List<Volunteer> real) {
        return real.stream().map(Volunteer::getId).toList().indexOf(offer.getVolunteer().getId());
    }

    private double minutes(GeoPoint from, VehicleType vehicle) {
        return travel.route(from, TestWorld.CRASH, vehicle).orElseThrow().minutes();
    }
}
