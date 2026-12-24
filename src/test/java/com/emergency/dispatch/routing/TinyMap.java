package com.emergency.dispatch.routing;

import java.util.List;
import java.util.Map;

/**
 * A hand-made road network, small enough to work out every answer by hand.
 *
 * <pre>
 *   H --30-- C --4-- J1 --5-- J2 --14-- A        X --1-- Y   (not connected to the rest)
 *            |2      |1       |2
 *            V       S        K
 * </pre>
 *
 * Numbers are kilometres. Every road is "trunk" at 60 km/h, so 1 km takes 1 minute. C, J1 and J2 are
 * junctions. H, V, S, K, A, X and Y are road ends.
 */
final class TinyMap {

    static final GeoPoint H = new GeoPoint(0, 0.00);
    static final GeoPoint C = new GeoPoint(0, 0.01);
    static final GeoPoint J1 = new GeoPoint(0, 0.02);
    static final GeoPoint J2 = new GeoPoint(0, 0.03);
    static final GeoPoint A = new GeoPoint(0, 0.04);
    static final GeoPoint V = new GeoPoint(-0.01, 0.01);
    static final GeoPoint S = new GeoPoint(-0.01, 0.02);
    static final GeoPoint K = new GeoPoint(-0.01, 0.03);
    static final GeoPoint X = new GeoPoint(0.10, 0.10);
    static final GeoPoint Y = new GeoPoint(0.10, 0.11);

    private static final List<GeoPoint> POINTS = List.of(H, C, J1, J2, A, V, S, K, X, Y);
    private static final List<String> NAMES = List.of("H", "C", "J1", "J2", "A", "V", "S", "K", "X", "Y");

    private TinyMap() {
    }

    static RoadNetwork network() {
        return network(speeds(1.0));
    }

    static RoadNetwork network(TravelSpeeds speeds) {
        return new RoadNetwork(nodes(), List.of(
                road(H, C, 30), road(C, J1, 4), road(J1, J2, 5), road(J2, A, 14),
                road(C, V, 2), road(J1, S, 1), road(J2, K, 2), road(X, Y, 1)), speeds);
    }

    /** Trunk 60 km/h and residential 30 km/h; off the road 6 km/h, so 0.1 km takes 1 minute. */
    static TravelSpeeds speeds(double ambulanceFactor) {
        return new TravelSpeeds(Map.of("trunk", 60.0, "residential", 30.0),
                Map.of(VehicleType.VOLUNTEER, 1.0, VehicleType.AMBULANCE, ambulanceFactor), 6, 2);
    }

    static List<RoadNode> nodes() {
        return POINTS.stream().map(p -> new RoadNode(NAMES.get(POINTS.indexOf(p)), p)).toList();
    }

    static RoadEdge road(GeoPoint from, GeoPoint to, double km) {
        return road(from, to, km, "trunk", false);
    }

    static RoadEdge road(GeoPoint from, GeoPoint to, double km, String roadClass, boolean oneWay) {
        return new RoadEdge(POINTS.indexOf(from), POINTS.indexOf(to), km, roadClass, "NH0", oneWay, List.of(from, to));
    }
}
