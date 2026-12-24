package com.emergency.dispatch.routing;

import com.emergency.dispatch.entity.enums.Tier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the committed OpenStreetMap data and the real speeds file.
 * Starts only {@link RoutingConfig}: no web server and no database, as the simulator will.
 */
@SpringBootTest(classes = RoutingConfig.class, webEnvironment = SpringBootTest.WebEnvironment.NONE)
class RealMapTest {

    private static final CareTimings TIMINGS = new CareTimings(3, 2, 2, 3, 3, 5);

    @Autowired private RoadNetwork network;
    @Autowired private MapDataService mapData;
    @Autowired private TravelTimeService travelTime;
    @Autowired private RendezvousService rendezvous;

    @Test
    void mapHasNh55HospitalsBasesAndAttribution() {
        RoadMap map = mapData.roadMap();
        assertTrue(map.roads().stream().anyMatch(road -> "NH55".equals(road.ref())));
        assertEquals(6, map.hospitals().size());
        assertTrue(map.hospitals().stream().noneMatch(hospital -> hospital.name().contains("Kiddo")));
        assertEquals(3, map.ambulanceBases().size());
        assertTrue(map.ambulanceBases().stream().allMatch(base -> base.name().contains("made up")));
        assertTrue(map.attribution().contains("ODbL"));
        for (RoadLine road : map.roads()) {
            for (GeoPoint point : road.points()) {
                assertTrue(point.latitude() >= map.southWest().latitude()
                        && point.latitude() <= map.northEast().latitude()
                        && point.longitude() >= map.southWest().longitude()
                        && point.longitude() <= map.northEast().longitude(), point.toString());
            }
        }
    }

    @Test
    void everyNodeCanBeReachedFromEveryOther() {
        // If node 0 reaches all nodes and all nodes reach node 0, every pair is connected.
        DriveTree fromFirst = network.drivesFrom(network.placeAt(0));
        SnappedPoint first = network.placeAt(0);
        for (int node = 0; node < network.nodes().size(); node++) {
            assertTrue(Double.isFinite(fromFirst.minutesToNode(node, VehicleType.VOLUNTEER)));
            assertTrue(Double.isFinite(
                    network.drivesFrom(network.placeAt(node)).minutesTo(first, VehicleType.VOLUNTEER)));
        }
    }

    @Test
    void everyHospitalAndBaseIsNearARoadAndReachable() {
        RoadMap map = mapData.roadMap();
        for (AmbulanceBase base : map.ambulanceBases()) {
            assertTrue(network.snap(base.location()).orElseThrow().offRoadKm() < 0.01, base.name());
            for (Hospital hospital : map.hospitals()) {
                assertTrue(network.snap(hospital.location()).orElseThrow().offRoadKm() < 0.1, hospital.name());
                assertTrue(travelTime.route(base.location(), hospital.location(), VehicleType.AMBULANCE).isPresent());
                assertTrue(travelTime.route(hospital.location(), base.location(), VehicleType.VOLUNTEER).isPresent());
            }
        }
    }

    @Test
    void distanceAndTimeOfASampleRouteAreSensible() {
        GeoPoint rairakhol = new GeoPoint(21.071808, 84.340605);
        GeoPoint handapa = new GeoPoint(20.951343, 84.68631);
        double straight = RoadNetwork.straightLineKm(rairakhol, handapa);
        Route route = travelTime.route(rairakhol, handapa, VehicleType.VOLUNTEER).orElseThrow();
        System.out.printf("Rairakhol to Handapa: straight %.1f km, by road %.1f km, %.1f min%n",
                straight, route.kilometres(), route.minutes());
        assertTrue(route.kilometres() >= straight);
        assertTrue(route.kilometres() < 2 * straight);
        double averageKmh = route.kilometres() / route.minutes() * 60;
        assertTrue(averageKmh >= 20 && averageKmh <= 50, "average speed " + averageKmh);

        // The drawn line must be as long as the stated distance, apart from small bends removed to save space.
        double drawn = 0;
        for (int i = 1; i < route.points().size(); i++) {
            drawn += RoadNetwork.straightLineKm(route.points().get(i - 1), route.points().get(i));
        }
        assertEquals(route.kilometres(), drawn, route.kilometres() * 0.02);
    }

    /** Random crash points on the roads, a random volunteer, and the base that is quickest to the crash. */
    private List<RendezvousInput> randomInputs(int count) {
        Random random = new Random(1);
        RoadMap map = mapData.roadMap();
        List<RendezvousInput> inputs = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            GeoPoint crash = randomRoadPoint(map, random);
            AmbulanceBase base = map.ambulanceBases().stream()
                    .min(Comparator.comparingDouble(b -> travelTime
                            .route(b.location(), crash, VehicleType.AMBULANCE).orElseThrow().minutes()))
                    .orElseThrow();
            inputs.add(new RendezvousInput(crash, randomRoadPoint(map, random), Tier.TRANSPORTER,
                    base.location(), map.hospitals(), TIMINGS));
        }
        return inputs;
    }

    private static GeoPoint randomRoadPoint(RoadMap map, Random random) {
        List<GeoPoint> points = map.roads().get(random.nextInt(map.roads().size())).points();
        return points.get(random.nextInt(points.size()));
    }

    @Test
    void resultsAgreeWithSeparateRoutes() {
        for (RendezvousInput input : randomInputs(200)) {
            RendezvousResult result = rendezvous.compare(input);
            double ambulance = minutes(input.ambulance(), input.crash(), VehicleType.AMBULANCE);
            double volunteer = minutes(input.volunteer(), input.crash(), VehicleType.VOLUNTEER);
            assertEquals(3 + ambulance, result.waitOption().paramedicContactMinutes(), 1e-6);
            if (result.meet() == null) {
                assertFalse(result.meetSuggested());
                continue;
            }
            GeoPoint meetingPoint = result.meet().meetingPoint().location();
            double volunteerThere = 2 + volunteer + 2 + 3
                    + minutes(input.crash(), meetingPoint, VehicleType.VOLUNTEER);
            double ambulanceThere = 3 + minutes(input.ambulance(), meetingPoint, VehicleType.AMBULANCE);
            assertEquals(Math.max(volunteerThere, ambulanceThere), result.meet().paramedicContactMinutes(), 1e-6);
            double toHospital = minutes(meetingPoint, result.meet().hospital().location(), VehicleType.AMBULANCE);
            assertEquals(result.meet().paramedicContactMinutes() + 3 + toHospital,
                    result.meet().hospitalMinutes(), 1e-6);
        }
    }

    private double minutes(GeoPoint from, GeoPoint to, VehicleType vehicle) {
        return travelTime.route(from, to, vehicle).orElseThrow().minutes();
    }

    @Test
    void manyThreadsGetTheSameAnswersQuickly() {
        List<RendezvousInput> inputs = randomInputs(500);
        inputs.forEach(rendezvous::compare); // warm up
        long start = System.nanoTime();
        List<RendezvousResult> oneByOne = inputs.stream().map(rendezvous::compare).toList();
        double millis = (System.nanoTime() - start) / 1e6 / inputs.size();
        System.out.printf("compare: %.2f ms each, one thread%n", millis);
        assertEquals(oneByOne, inputs.parallelStream().map(rendezvous::compare).toList());
        assertTrue(millis < 50, "compare is far too slow: " + millis + " ms"); // generous, for slow computers
    }
}
