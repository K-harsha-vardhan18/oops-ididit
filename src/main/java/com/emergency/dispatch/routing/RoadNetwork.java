package com.emergency.dispatch.routing;

import com.emergency.dispatch.util.HaversineUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * The road network: nodes (junctions and road ends) joined by edges (stretches of road).
 * It never changes after it is built, so many threads can use it at once.
 */
public class RoadNetwork {

    private static final double KM_PER_DEGREE = 6371.0 * Math.PI / 180;

    /** A drive along one road, from one position on it to another, in kilometres from its "from" end. */
    record Leg(int edge, double startKm, double endKm) {
        double km() {
            return Math.abs(endKm - startKm);
        }
    }

    /** One permitted way to leave a node. */
    record Exit(int toNode, double minutes, Leg leg) {
    }

    private final List<RoadNode> nodes;
    private final List<RoadEdge> edges;
    private final TravelSpeeds speeds;
    private final double[] minutesPerKm;        // by edge, before the vehicle factor
    private final double[][] shapeKm;           // by edge: distance of each shape point from the "from" end
    private final List<List<Exit>> exits;       // by node
    private final List<Set<Integer>> neighbours; // by node, ignoring one-way rules
    private final List<Set<String>> refs;       // by node: road numbers that meet there

    public RoadNetwork(List<RoadNode> nodes, List<RoadEdge> edges, TravelSpeeds speeds) {
        this.nodes = List.copyOf(nodes);
        this.edges = List.copyOf(edges);
        this.speeds = speeds;
        minutesPerKm = new double[edges.size()];
        shapeKm = new double[edges.size()][];
        exits = new ArrayList<>();
        neighbours = new ArrayList<>();
        refs = new ArrayList<>();
        for (int i = 0; i < nodes.size(); i++) {
            exits.add(new ArrayList<>());
            neighbours.add(new HashSet<>());
            refs.add(new TreeSet<>());
        }
        for (int i = 0; i < edges.size(); i++) {
            addEdge(i, edges.get(i));
        }
    }

    private void addEdge(int index, RoadEdge edge) {
        minutesPerKm[index] = 60 / speeds.kmh(edge.roadClass());
        shapeKm[index] = shapeDistances(edge);
        double minutes = edge.km() * minutesPerKm[index];
        exits.get(edge.from()).add(new Exit(edge.to(), minutes, new Leg(index, 0, edge.km())));
        if (!edge.oneWay()) {
            exits.get(edge.to()).add(new Exit(edge.from(), minutes, new Leg(index, edge.km(), 0)));
        }
        neighbours.get(edge.from()).add(edge.to());
        neighbours.get(edge.to()).add(edge.from());
        if (edge.ref() != null) {
            refs.get(edge.from()).add(edge.ref());
            refs.get(edge.to()).add(edge.ref());
        }
    }

    /** The drawn shape is slightly shorter than the real road, so it is stretched to the real length. */
    private static double[] shapeDistances(RoadEdge edge) {
        List<GeoPoint> points = edge.points();
        double[] distances = new double[points.size()];
        for (int i = 1; i < distances.length; i++) {
            distances[i] = distances[i - 1] + straightLineKm(points.get(i - 1), points.get(i));
        }
        double drawnKm = distances[distances.length - 1];
        for (int i = 1; i < distances.length; i++) {
            distances[i] = drawnKm == 0 ? edge.km() : distances[i] / drawnKm * edge.km();
        }
        return distances;
    }

    static double straightLineKm(GeoPoint a, GeoPoint b) {
        return HaversineUtil.distanceInKm(a.latitude(), a.longitude(), b.latitude(), b.longitude());
    }

    /** Finds the nearest point on any road, or empty if the place is unknown or too far from every road. */
    Optional<SnappedPoint> snap(GeoPoint place) {
        if (place == null) {
            return Optional.empty();
        }
        // Over a few kilometres the earth is flat enough to work in x and y, in km from the place.
        double kmPerLongitude = KM_PER_DEGREE * Math.cos(Math.toRadians(place.latitude()));
        double nearestSquared = speeds.maxOffRoadKm() * speeds.maxOffRoadKm();
        int nearestEdge = -1;
        double nearestEdgeKm = 0;
        for (int e = 0; e < edges.size(); e++) {
            List<GeoPoint> points = edges.get(e).points();
            double x1 = (points.get(0).longitude() - place.longitude()) * kmPerLongitude;
            double y1 = (points.get(0).latitude() - place.latitude()) * KM_PER_DEGREE;
            for (int i = 1; i < points.size(); i++) {
                double x2 = (points.get(i).longitude() - place.longitude()) * kmPerLongitude;
                double y2 = (points.get(i).latitude() - place.latitude()) * KM_PER_DEGREE;
                double dx = x2 - x1;
                double dy = y2 - y1;
                double lengthSquared = dx * dx + dy * dy;
                double share = lengthSquared == 0 ? 0
                        : Math.clamp(-(x1 * dx + y1 * dy) / lengthSquared, 0.0, 1.0);
                double x = x1 + share * dx;
                double y = y1 + share * dy;
                double distanceSquared = x * x + y * y;
                if (distanceSquared < nearestSquared) {
                    nearestSquared = distanceSquared;
                    nearestEdge = e;
                    nearestEdgeKm = shapeKm[e][i - 1] + share * (shapeKm[e][i] - shapeKm[e][i - 1]);
                }
                x1 = x2;
                y1 = y2;
            }
        }
        return nearestEdge < 0 ? Optional.empty()
                : Optional.of(new SnappedPoint(place, nearestEdge, nearestEdgeKm, Math.sqrt(nearestSquared)));
    }

    /** A node as a starting place. Every node in the network touches at least one road. */
    SnappedPoint placeAt(int node) {
        for (int e = 0; e < edges.size(); e++) {
            RoadEdge edge = edges.get(e);
            if (edge.from() == node || edge.to() == node) {
                return new SnappedPoint(nodes.get(node).location(), e, edge.from() == node ? 0 : edge.km(), 0);
            }
        }
        throw new IllegalArgumentException("No road touches node " + node);
    }

    /** Fastest drives from one place to every node, found with one search. */
    DriveTree drivesFrom(SnappedPoint start) {
        return new DriveTree(this, start);
    }

    /** The shape of a leg, in driving order, including both ends. */
    List<GeoPoint> shapeOf(Leg leg) {
        List<GeoPoint> points = edges.get(leg.edge()).points();
        double[] distances = shapeKm[leg.edge()];
        double low = Math.min(leg.startKm(), leg.endKm());
        double high = Math.max(leg.startKm(), leg.endKm());
        List<GeoPoint> shape = new ArrayList<>();
        shape.add(pointAt(points, distances, low));
        for (int i = 0; i < distances.length; i++) {
            if (distances[i] > low && distances[i] < high) {
                shape.add(points.get(i));
            }
        }
        shape.add(pointAt(points, distances, high));
        if (leg.startKm() > leg.endKm()) {
            Collections.reverse(shape);
        }
        return shape;
    }

    private static GeoPoint pointAt(List<GeoPoint> points, double[] distances, double km) {
        int i = 1;
        while (i < distances.length - 1 && distances[i] < km) {
            i++;
        }
        double span = distances[i] - distances[i - 1];
        double share = span == 0 ? 0 : Math.clamp((km - distances[i - 1]) / span, 0.0, 1.0);
        GeoPoint a = points.get(i - 1);
        GeoPoint b = points.get(i);
        if (share == 0) {
            return a;
        }
        if (share == 1) {
            return b;
        }
        return new GeoPoint(a.latitude() + share * (b.latitude() - a.latitude()),
                a.longitude() + share * (b.longitude() - a.longitude()));
    }

    double minutesOnEdge(int edge, double km) {
        return km * minutesPerKm[edge];
    }

    double offRoadMinutes(SnappedPoint place) {
        return place.offRoadKm() / speeds.offRoadSpeed() * 60;
    }

    double speedFactor(VehicleType vehicle) {
        return speeds.vehicleFactor().get(vehicle);
    }

    List<Exit> exitsOf(int node) {
        return exits.get(node);
    }

    /** At least three roads meet here, so it is a real junction and not a road end or a change of road type. */
    boolean isJunction(int node) {
        return neighbours.get(node).size() >= 3;
    }

    /** Road numbers that meet at this node, in alphabetical order. */
    Set<String> refsAt(int node) {
        return refs.get(node);
    }

    public List<RoadNode> nodes() {
        return nodes;
    }

    public List<RoadEdge> edges() {
        return edges;
    }
}
