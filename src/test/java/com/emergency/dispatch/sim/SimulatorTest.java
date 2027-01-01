package com.emergency.dispatch.sim;

import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.routing.GeoPoint;
import com.emergency.dispatch.routing.OsmMapData;
import com.emergency.dispatch.routing.RoutingConfig;
import com.emergency.dispatch.routing.TravelSpeeds;
import com.emergency.dispatch.routing.TravelTimeService;
import com.emergency.dispatch.routing.VehicleType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Runs the whole simulator with few crashes on the real map, without web server or database. */
@SpringBootTest(classes = RoutingConfig.class, webEnvironment = SpringBootTest.WebEnvironment.NONE)
class SimulatorTest {

    @Autowired private ApplicationContext context;
    @Autowired private OsmMapData data;
    @Autowired private TravelSpeeds speeds;
    @Autowired private TravelTimeService travel;

    private static SimSettings small(long seed) {
        return new SimSettings(seed, 40, List.of(5, 15), List.of(0, 20), 15, 20, 0.50, 0.25, 0.50);
    }

    @Test
    void sameSeedGivesIdenticalFilesAndAnotherSeedDoesNot() {
        var first = Simulator.files(Simulator.simulate(context, small(1)));
        assertEquals(first, Simulator.files(Simulator.simulate(context, small(1))));
        assertNotEquals(first.get("main.csv"), Simulator.files(Simulator.simulate(context, small(2))).get("main.csv"));
        assertEquals(41, first.get("main.csv").lines().count());
        assertTrue(first.values().stream().noneMatch(text -> text.contains("\r") || text.contains("NaN")));
    }

    @ParameterizedTest
    @EnumSource(AskingOrder.class)
    void everyCrashIsCountedOnceAndMeetFollowsTheRule(AskingOrder order) {
        SimReport report = Simulator.simulate(context, small(1)).get(order);
        assertEquals(4, report.scenarios().size());
        for (Summary summary : report.scenarios()) {
            assertEquals(order, summary.scenario().order());
            assertEquals(40, summary.counted() + summary.leftOutTotal());
            assertEquals(summary.counted(), summary.groups().values().stream().mapToInt(Integer::intValue).sum());
        }
        assertTrue(report.main().suggested() > 0);
        for (CrashResult result : report.mainCrashes()) {
            if (result.suggested()) {
                assertEquals(Tier.TRANSPORTER, result.tier());
                assertTrue(result.volunteerArrival() < result.ambulanceArrival());
                assertTrue(result.contactSaved() >= report.timings().minContactGain() - 1e-6);
                assertTrue(result.hospitalSaved() >= -1e-6);
                assertTrue(result.meetingCheck().realContact() >= result.meetTimes().contact() - 1e-6);
            } else {
                assertEquals(result.waitTimes(), result.meetTimes());
            }
            if (result.tier() != Tier.TRANSPORTER) {
                assertEquals(result.waitTimes(), result.directTimes());
            }
            assertEquals(result.ambulanceArrival(), result.ambulanceAloneTimes().firstHelper(), 1e-9);
        }
    }

    @Test
    void bothOrdersUseTheSameCrashes_andOnlyTheAskingDiffers() {
        var reports = Simulator.simulate(context, small(1));
        List<CrashResult> old = reports.get(AskingOrder.ONE_AT_A_TIME).mainCrashes();
        List<CrashResult> now = reports.get(AskingOrder.TWO_SEARCHES).mainCrashes();
        int two = 0;
        for (int i = 0; i < old.size(); i++) {
            assertSame(old.get(i).crash(), now.get(i).crash());
            assertEquals(old.get(i).ambulanceAloneTimes(), now.get(i).ambulanceAloneTimes());
            assertFalse(old.get(i).twoVolunteers());
            // Without a volunteer who accepts, nobody helps in either order.
            assertEquals(old.get(i).tier() == null, now.get(i).tier() == null);

            CrashResult result = now.get(i);
            if (result.twoVolunteers()) {
                two++;
                assertEquals(Tier.TRANSPORTER, result.tier());
                assertTrue(result.waitTimes().firstHelper() <= result.otherArrival());
                assertTrue(result.waitTimes().firstHelper() <= result.volunteerArrival());
            }
        }
        assertTrue(two > 0);
        assertEquals(two, reports.get(AskingOrder.TWO_SEARCHES).main().twoVolunteers());
    }

    @Test
    void crashesAreOnRoadsThatAreNotResidential() {
        for (Crash crash : CrashGenerator.generate(small(3), data.edges())) {
            assertNotEquals("residential", crash.roadClass());
            // Driving from a place to itself includes the way to the nearest road and back.
            assertEquals(0, travel.route(crash.place(), crash.place(), VehicleType.VOLUNTEER)
                    .orElseThrow().minutes(), 1e-6);
        }
    }

    @Test
    void addedCrossingsOnlyMakeDrivesShorter() {
        Nh55Crossings.Result crossings = Nh55Crossings.addTo(data);
        assertTrue(crossings.added() > 0);
        double before = data.edges().stream().mapToDouble(edge -> edge.km()).sum();
        double after = crossings.data().edges().stream().mapToDouble(edge -> edge.km()).sum();
        assertEquals(before, after, 0.05 * crossings.added());

        TravelTimeService open = SimMap.of(crossings.data(), speeds).travel();
        boolean shorter = false;
        List<Crash> crashes = CrashGenerator.generate(small(4), data.edges());
        for (int i = 1; i < crashes.size(); i++) {
            GeoPoint from = crashes.get(i - 1).place();
            GeoPoint to = crashes.get(i).place();
            double normal = travel.route(from, to, VehicleType.AMBULANCE).orElseThrow().minutes();
            double changed = open.route(from, to, VehicleType.AMBULANCE).orElseThrow().minutes();
            assertTrue(changed <= normal + 1e-6);
            shorter |= changed < normal - 0.01;
        }
        assertTrue(shorter);
    }

    @Test
    void lowerSpeedsMakeEveryDriveLonger() {
        TravelTimeService slow = SimMap.of(data, Simulator.slower(speeds)).travel();
        List<Crash> crashes = CrashGenerator.generate(small(5), data.edges());
        GeoPoint from = crashes.get(0).place();
        GeoPoint to = crashes.get(1).place();
        assertEquals(travel.route(from, to, VehicleType.AMBULANCE).orElseThrow().minutes() / 0.8,
                slow.route(from, to, VehicleType.AMBULANCE).orElseThrow().minutes(), 1e-6);
    }

    @Test
    void ambulancePositionIsOnItsWay() {
        GeoPoint base = data.roadMap().ambulanceBases().getFirst().location();
        GeoPoint crash = CrashGenerator.generate(small(6), data.edges()).getFirst().place();
        double all = travel.route(base, crash, VehicleType.AMBULANCE).orElseThrow().minutes();
        GeoPoint half = MeetingCheck.positionAfter(travel, base, crash, all / 2);
        assertEquals(all / 2, travel.route(base, half, VehicleType.AMBULANCE).orElseThrow().minutes(), 1e-3);
        assertEquals(all / 2, travel.route(half, crash, VehicleType.AMBULANCE).orElseThrow().minutes(), 1e-3);
    }

    @Test
    void groupsFollowTheAgreedWords() {
        assertEquals(Group.NO_VOLUNTEER_COULD_HELP, CrashSimulator.group(false, false, null, 10));
        assertEquals(Group.NO_VOLUNTEER_COULD_HELP, CrashSimulator.group(false, true, 11.0, 10));
        assertEquals(Group.MEET_NO_BETTER, CrashSimulator.group(false, true, 9.0, 10));
        assertEquals(Group.VOLUNTEER_MAY_NOT_DRIVE, CrashSimulator.group(false, false, 9.0, 10));
        assertEquals(Group.MEET_SUGGESTED, CrashSimulator.group(true, true, 9.0, 10));
    }

    @Test
    void settingsAreTheOnesFixedBeforeTheFirstRun() {
        SimSettings fixed = SimSettings.FIXED;
        assertEquals(new SimSettings(2027, 2000, List.of(25, 75, 225), List.of(0, 10, 20), 75, 0, 0.5, 0.25, 0.5),
                fixed);
        assertEquals(0.25, fixed.transporterShare());
    }
}
