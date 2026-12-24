package com.emergency.dispatch.routing;

import com.emergency.dispatch.entity.enums.Tier;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.emergency.dispatch.routing.NotSuggestedReason.GAIN_TOO_SMALL;
import static com.emergency.dispatch.routing.NotSuggestedReason.HOSPITAL_LATER;
import static com.emergency.dispatch.routing.NotSuggestedReason.NOT_TRANSPORTER;
import static com.emergency.dispatch.routing.NotSuggestedReason.NO_ROUTE;
import static com.emergency.dispatch.routing.NotSuggestedReason.NO_VOLUNTEER;
import static com.emergency.dispatch.routing.NotSuggestedReason.VOLUNTEER_NOT_BEFORE_AMBULANCE;
import static com.emergency.dispatch.routing.TinyMap.A;
import static com.emergency.dispatch.routing.TinyMap.C;
import static com.emergency.dispatch.routing.TinyMap.H;
import static com.emergency.dispatch.routing.TinyMap.J1;
import static com.emergency.dispatch.routing.TinyMap.J2;
import static com.emergency.dispatch.routing.TinyMap.K;
import static com.emergency.dispatch.routing.TinyMap.V;
import static com.emergency.dispatch.routing.TinyMap.X;
import static com.emergency.dispatch.routing.TinyMap.Y;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Hand-worked answers on {@link TinyMap}, where 1 km takes 1 minute.
 *
 * <p>Main example: crash at C, volunteer at V, ambulance at A, hospitals at H and K.
 * Delays: dispatch 3, response 2, decision 2, loading 3, transfer 3, minimum gain 5.
 *
 * <pre>
 * Wait:    A to C is 14 + 5 + 4 = 23.  Contact = 3 + 23 = 26.
 *          C to K is 4 + 5 + 2 = 11, C to H is 30, so K.  Hospital = 26 + 3 + 11 = 40.
 * Volunteer at the crash = 2 + 2 = 4.  Ready to leave = 4 + 2 + 3 = 9.
 * Meet:    at J1: volunteer 9 + 4 = 13, ambulance 3 + 14 + 5 = 22, contact 22.
 *          at J2: volunteer 9 + 9 = 18, ambulance 3 + 14     = 17, contact 18.  Best.
 *          J2 to K is 2.  Hospital = 18 + 3 + 2 = 23.  Gain = 26 - 18 = 8.
 * Direct:  hospital = 9 + 11 = 20.
 * </pre>
 */
class RoadRendezvousServiceTest {

    private static final double EXACT = 1e-6;
    private static final CareTimings TIMINGS = new CareTimings(3, 2, 2, 3, 3, 5);
    private static final Hospital AT_H = new Hospital("h", "Hospital H", H);
    private static final Hospital AT_K = new Hospital("k", "Hospital K", K);
    private static final List<Hospital> HOSPITALS = List.of(AT_H, AT_K);

    private final RoadNetwork network = TinyMap.network();
    private final RendezvousService service =
            new RoadRendezvousService(network, new MeetingPointLabels(network, List.of()));

    private RendezvousResult compare(GeoPoint volunteer, Tier tier, List<Hospital> hospitals, CareTimings timings) {
        return service.compare(new RendezvousInput(C, volunteer, tier, A, hospitals, timings));
    }

    @Test
    void waitMeetAndDirectMatchTheHandCalculation() {
        RendezvousResult result = compare(V, Tier.TRANSPORTER, HOSPITALS, TIMINGS);

        CareOption wait = result.waitOption();
        assertEquals(4, wait.firstHelperMinutes(), EXACT);
        assertEquals(26, wait.paramedicContactMinutes(), EXACT);
        assertEquals(40, wait.hospitalMinutes(), EXACT);
        assertEquals(AT_K, wait.hospital());
        assertNull(wait.meetingPoint());
        assertEquals(List.of(), wait.volunteerRoute());
        assertEquals(List.of(A, J2, J1, C), wait.ambulanceRoute());

        CareOption meet = result.meet();
        assertEquals("J2", meet.meetingPoint().nodeId());
        assertEquals("NH0 junction at 0.0000, 0.0300", meet.meetingPoint().label());
        assertEquals(4, meet.firstHelperMinutes(), EXACT);
        assertEquals(18, meet.paramedicContactMinutes(), EXACT);
        assertEquals(23, meet.hospitalMinutes(), EXACT);
        assertEquals(AT_K, meet.hospital());
        assertEquals(List.of(C, J1, J2), meet.volunteerRoute());
        assertEquals(List.of(A, J2), meet.ambulanceRoute());

        CareOption direct = result.direct();
        assertEquals(4, direct.firstHelperMinutes(), EXACT);
        assertEquals(20, direct.hospitalMinutes(), EXACT);
        assertEquals(20, direct.paramedicContactMinutes(), EXACT);
        assertEquals(List.of(C, J1, J2, K), direct.volunteerRoute());
        assertEquals(List.of(), direct.ambulanceRoute());

        assertTrue(result.meetSuggested());
        assertEquals(List.of(), result.reasons());
    }

    @Test
    void gainOfExactlyTheMinimumIsEnough() {
        // The gain is 8, so a minimum of 8 passes and 8.01 does not.
        assertTrue(compare(V, Tier.TRANSPORTER, HOSPITALS, new CareTimings(3, 2, 2, 3, 3, 8)).meetSuggested());
        assertEquals(List.of(GAIN_TOO_SMALL),
                compare(V, Tier.TRANSPORTER, HOSPITALS, new CareTimings(3, 2, 2, 3, 3, 8.01)).reasons());
    }

    @Test
    void noVolunteer() {
        // Only the ambulance comes, so it is also the first helper: 26.
        RendezvousResult result = compare(null, null, HOSPITALS, TIMINGS);
        assertEquals(List.of(NO_VOLUNTEER), result.reasons());
        assertFalse(result.meetSuggested());
        assertEquals(26, result.waitOption().firstHelperMinutes(), EXACT);
        assertNull(result.meet());
        assertNull(result.direct());
    }

    @Test
    void notATransporter() {
        // The best Meet is still calculated, because the dispatcher sees it, but it is not suggested.
        for (Tier tier : List.of(Tier.HELPER, Tier.FIRST_AIDER)) {
            RendezvousResult result = compare(V, tier, HOSPITALS, TIMINGS);
            assertEquals(List.of(NOT_TRANSPORTER), result.reasons());
            assertFalse(result.meetSuggested());
            assertEquals(18, result.meet().paramedicContactMinutes(), EXACT);
        }
    }

    @Test
    void volunteerNotBeforeAmbulance() {
        // A late volunteer also has too little gain with normal settings. To see this rule fail alone,
        // the minimum gain is switched off (-100), and decision and transfer take no time.
        // Volunteer at the crash = 24 + 2 = 26, the same as the ambulance: not before it.
        // Ready = 26 + 3 = 29.  At J1: volunteer 33, ambulance 22, contact 33.  At J2: 29 + 9 = 38.
        // C itself would give 29, but the crash is not a meeting point.
        // Hospital = 33 + 0 + 5 + 2 = 40, the same as Wait: not later.
        RendezvousResult result =
                compare(V, Tier.TRANSPORTER, HOSPITALS, new CareTimings(3, 24, 0, 3, 0, -100));
        assertEquals(List.of(VOLUNTEER_NOT_BEFORE_AMBULANCE), result.reasons());
        assertEquals("J1", result.meet().meetingPoint().nodeId());
        assertEquals(33, result.meet().paramedicContactMinutes(), EXACT);
        assertEquals(40, result.meet().hospitalMinutes(), EXACT);
        assertEquals(40, result.waitOption().hospitalMinutes(), EXACT);
    }

    @Test
    void gainTooSmall() {
        // Response takes 6 instead of 2: volunteer at the crash 8, ready 13.
        // J1: volunteer 17, ambulance 22, contact 22.  J2: volunteer 22, ambulance 17, contact 22.
        // Gain = 26 - 22 = 4, below 5.  On a tie the junction nearer the crash is used: J1.
        // Hospital = 22 + 3 + 5 + 2 = 32, earlier than Wait (40).
        RendezvousResult result =
                compare(V, Tier.TRANSPORTER, HOSPITALS, new CareTimings(3, 6, 2, 3, 3, 5));
        assertEquals(List.of(GAIN_TOO_SMALL), result.reasons());
        assertEquals("J1", result.meet().meetingPoint().nodeId());
        assertEquals(22, result.meet().paramedicContactMinutes(), EXACT);
        assertEquals(32, result.meet().hospitalMinutes(), EXACT);
    }

    @Test
    void hospitalLaterThanWait() {
        // The only hospital is at V, 2 from the crash and away from the ambulance.
        // Wait: 26 + 3 + 2 = 31.  Meet: contact at J2 18 (gain 8), then 18 + 3 + 9 + 2 = 32.
        RendezvousResult result =
                compare(V, Tier.TRANSPORTER, List.of(new Hospital("v", "Hospital V", V)), TIMINGS);
        assertEquals(List.of(HOSPITAL_LATER), result.reasons());
        assertEquals(31, result.waitOption().hospitalMinutes(), EXACT);
        assertEquals(32, result.meet().hospitalMinutes(), EXACT);
    }

    @Test
    void noRoute() {
        // The volunteer is on a road that is not connected to the crash.
        RendezvousResult result = compare(X, Tier.TRANSPORTER, HOSPITALS, TIMINGS);
        assertEquals(List.of(NO_ROUTE), result.reasons());
        assertEquals(26, result.waitOption().firstHelperMinutes(), EXACT);
        assertNull(result.meet());
        assertNull(result.direct());

        // The ambulance is on that road instead: no Wait and no Meet, but Direct still works.
        result = service.compare(new RendezvousInput(C, V, Tier.TRANSPORTER, Y, HOSPITALS, TIMINGS));
        assertEquals(List.of(NO_ROUTE), result.reasons());
        assertNull(result.waitOption());
        assertNull(result.meet());
        assertNotNull(result.direct());

        // The crash is hundreds of kilometres from any road.
        result = service.compare(new RendezvousInput(
                new GeoPoint(10, 10), V, Tier.TRANSPORTER, A, HOSPITALS, TIMINGS));
        assertEquals(new RendezvousResult(null, null, null, false, List.of(NO_ROUTE)), result);
    }

    @Test
    void everyFailingRuleIsListed() {
        // A helper with a 24 minute response: ready 2 + 24 + 2 + 3 = 31, contact at J1 = 35, later than Wait (26).
        // Hospital = 35 + 3 + 5 + 2 = 45, later than Wait (40).
        assertEquals(List.of(NOT_TRANSPORTER, VOLUNTEER_NOT_BEFORE_AMBULANCE, GAIN_TOO_SMALL, HOSPITAL_LATER),
                compare(V, Tier.HELPER, HOSPITALS, new CareTimings(3, 24, 2, 3, 3, 5)).reasons());
    }

    @Test
    void noJunctionBetweenCrashAndAmbulance() {
        // Crash at A, ambulance halfway along the road from J2 to A: there is no junction to meet at.
        GeoPoint halfway = new GeoPoint(0, 0.035);
        RendezvousResult result = service.compare(
                new RendezvousInput(A, V, Tier.TRANSPORTER, halfway, HOSPITALS, TIMINGS));
        assertNull(result.meet());
        assertFalse(result.meetSuggested());
        assertTrue(result.reasons().contains(NO_ROUTE));
        // Ambulance: 3 + 7 = 10.
        assertEquals(10, result.waitOption().paramedicContactMinutes(), EXACT);
    }

    @Test
    void fasterAmbulanceChangesOnlyTheAmbulanceTimes() {
        // The ambulance drives twice as fast. Wait: 3 + 23/2 = 14.5, hospital 14.5 + 3 + 11/2 = 23.
        // Direct is driven by the volunteer and stays 20.
        RoadNetwork fast = TinyMap.network(TinyMap.speeds(2.0));
        RendezvousResult result = new RoadRendezvousService(fast, new MeetingPointLabels(fast, List.of()))
                .compare(new RendezvousInput(C, V, Tier.TRANSPORTER, A, HOSPITALS, TIMINGS));
        assertEquals(14.5, result.waitOption().paramedicContactMinutes(), EXACT);
        assertEquals(23, result.waitOption().hospitalMinutes(), EXACT);
        assertEquals(20, result.direct().hospitalMinutes(), EXACT);
    }

    @Test
    void labelNamesTheNearestPlace() {
        // One hundredth of a degree is about 1.1 km. J1 is east of a village at C.
        MeetingPointLabels labels = new MeetingPointLabels(network, List.of(new Place("Testpur", C)));
        assertEquals("NH0 junction near Testpur", labels.labelFor(1));
        assertEquals("NH0 junction, about 1 km east of Testpur", labels.labelFor(2));
        assertEquals("NH0 junction, about 2 km east of Testpur", labels.labelFor(3));
    }
}
