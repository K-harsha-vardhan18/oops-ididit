package com.emergency.dispatch.routing;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static com.emergency.dispatch.routing.TinyMap.A;
import static com.emergency.dispatch.routing.TinyMap.C;
import static com.emergency.dispatch.routing.TinyMap.H;
import static com.emergency.dispatch.routing.TinyMap.J1;
import static com.emergency.dispatch.routing.TinyMap.J2;
import static com.emergency.dispatch.routing.TinyMap.K;
import static com.emergency.dispatch.routing.TinyMap.V;
import static com.emergency.dispatch.routing.TinyMap.X;
import static com.emergency.dispatch.routing.TinyMap.road;
import static com.emergency.dispatch.routing.VehicleType.AMBULANCE;
import static com.emergency.dispatch.routing.VehicleType.VOLUNTEER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoadTravelTimeServiceTest {

    private static final double EXACT = 1e-6;

    private final TravelTimeService service = new RoadTravelTimeService(TinyMap.network());

    @Test
    void fastestRouteAcrossSeveralRoads() {
        // V to K: 2 + 4 + 5 + 2 = 13 km at 60 km/h = 13 minutes.
        Route route = service.route(V, K, VOLUNTEER).orElseThrow();
        assertEquals(13, route.kilometres(), EXACT);
        assertEquals(13, route.minutes(), EXACT);
        assertEquals(List.of(V, C, J1, J2, K), route.points());
    }

    @Test
    void fasterRoadBeatsShorterRoad() {
        // C to J2: straight on a residential road is 8 km at 30 km/h = 16 minutes.
        // Through J1 on trunk roads it is 5 + 5 = 10 km at 60 km/h = 10 minutes.
        TravelTimeService choice = new RoadTravelTimeService(new RoadNetwork(TinyMap.nodes(), List.of(
                road(C, J2, 8, "residential", false), road(C, J1, 5), road(J1, J2, 5)), TinyMap.speeds(1)));
        Route route = choice.route(C, J2, VOLUNTEER).orElseThrow();
        assertEquals(10, route.minutes(), EXACT);
        assertEquals(10, route.kilometres(), EXACT);
        assertEquals(List.of(C, J1, J2), route.points());
    }

    @Test
    void oneWayRoadIsOnlyDrivenForwards() {
        // A one-way road C to J1 (1 km), then J1 to V (2 km) and V to C (3 km), both two-way.
        TravelTimeService loop = new RoadTravelTimeService(new RoadNetwork(TinyMap.nodes(), List.of(
                road(C, J1, 1, "trunk", true), road(J1, V, 2), road(V, C, 3)), TinyMap.speeds(1)));
        assertEquals(1, loop.route(C, J1, VOLUNTEER).orElseThrow().minutes(), EXACT);
        assertEquals(5, loop.route(J1, C, VOLUNTEER).orElseThrow().minutes(), EXACT); // 2 + 3, the long way round

        GeoPoint quarter = new GeoPoint(0, 0.0125);
        GeoPoint middle = new GeoPoint(0, 0.015);
        assertEquals(0.25, loop.route(quarter, middle, VOLUNTEER).orElseThrow().minutes(), EXACT);
        // Back from the middle to the quarter: 0.5 to J1, 2, 3, then 0.25 forwards = 5.75.
        assertEquals(5.75, loop.route(middle, quarter, VOLUNTEER).orElseThrow().minutes(), EXACT);
    }

    @Test
    void placesOffTheRoadAddAStraightLineAtOffRoadSpeed() {
        // 0.001 degrees north of the middle of the road C to J1. A tenth of a km takes 1 minute at 6 km/h.
        GeoPoint field = new GeoPoint(0.001, 0.015);
        double offRoadKm = 0.001 * 6371 * Math.PI / 180; // about 0.111
        Route route = service.route(field, J1, VOLUNTEER).orElseThrow();
        assertEquals(2 + offRoadKm, route.kilometres(), 1e-4);
        assertEquals(2 + offRoadKm * 10, route.minutes(), 1e-3);
        assertEquals(field, route.points().getFirst());
        assertEquals(J1, route.points().getLast());
        assertEquals(3, route.points().size()); // field, the road below it, J1
    }

    @Test
    void ambulanceFactorMultipliesTheSpeed() {
        TravelTimeService fast = new RoadTravelTimeService(TinyMap.network(TinyMap.speeds(2)));
        assertEquals(23, fast.route(A, C, VOLUNTEER).orElseThrow().minutes(), EXACT);
        assertEquals(11.5, fast.route(A, C, AMBULANCE).orElseThrow().minutes(), EXACT);
    }

    @Test
    void sameStartAndEnd() {
        Route route = service.route(J1, J1, VOLUNTEER).orElseThrow();
        assertEquals(0, route.minutes(), EXACT);
        assertEquals(List.of(J1, J1), route.points());
    }

    @Test
    void emptyWhenThereIsNoWay() {
        assertTrue(service.route(H, X, VOLUNTEER).isEmpty(), "roads not connected");
        assertTrue(service.route(new GeoPoint(0.03, 0.02), H, VOLUNTEER).isEmpty(), "over 2 km from any road");
        assertTrue(service.route(null, H, VOLUNTEER).isEmpty(), "unknown position");
    }

    @Test
    void missingOrUselessSpeedsAreRefused() {
        Map<VehicleType, Double> factors = Map.of(VOLUNTEER, 1.0, AMBULANCE, 1.0);
        assertThrows(IllegalArgumentException.class, () -> new TravelSpeeds(Map.of("trunk", 0.0), factors, 6, 2));
        assertThrows(IllegalArgumentException.class,
                () -> new TravelSpeeds(Map.of("trunk", 60.0), Map.of(VOLUNTEER, 1.0), 6, 2));
        TravelSpeeds trunkOnly = new TravelSpeeds(Map.of("trunk", 60.0), factors, 6, 2);
        assertEquals(60, trunkOnly.kmh("trunk_link"));
        assertThrows(IllegalArgumentException.class, () -> trunkOnly.kmh("track"));
    }
}
