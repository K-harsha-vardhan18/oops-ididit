package com.emergency.dispatch.routing;

import com.emergency.dispatch.routing.RoadNetwork.Exit;
import com.emergency.dispatch.routing.RoadNetwork.Leg;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.PriorityQueue;

/**
 * The fastest drives from one starting place to every node, found with Dijkstra's algorithm: always
 * continue from the node that can be reached soonest. One search answers "how long to ...?" for any
 * number of destinations.
 *
 * <p>Times are stored before the vehicle factor. The factor is the same on every road, so it changes
 * the time but never the choice of route, and one search serves both vehicle types.
 */
class DriveTree {

    /** Positions closer than this (1 mm) count as the same place. */
    private static final double SAME_PLACE_KM = 1e-6;

    private record Visit(int node, double minutes) {
    }

    /** The end of a drive: the last node passed (or -1 if none) and the final leg after it. */
    private record Ending(int lastNode, Leg leg, double minutes) {
    }

    private final RoadNetwork network;
    private final SnappedPoint start;
    private final double[] minutes;     // by node, including the off-road distance at the start
    private final int[] previousNode;   // -1: reached straight from the start
    private final Leg[] lastLeg;

    DriveTree(RoadNetwork network, SnappedPoint start) {
        this.network = network;
        this.start = start;
        int size = network.nodes().size();
        minutes = new double[size];
        Arrays.fill(minutes, Double.POSITIVE_INFINITY);
        previousNode = new int[size];
        Arrays.fill(previousNode, -1);
        lastLeg = new Leg[size];
        search();
    }

    private void search() {
        PriorityQueue<Visit> queue = new PriorityQueue<>((a, b) -> Double.compare(a.minutes(), b.minutes()));
        RoadEdge edge = network.edges().get(start.edge());
        double offRoad = network.offRoadMinutes(start);
        reach(queue, edge.to(), -1, new Leg(start.edge(), start.edgeKm(), edge.km()), offRoad);
        // Backwards along a one-way road is not allowed, unless we are already at its beginning.
        if (!edge.oneWay() || start.edgeKm() < SAME_PLACE_KM) {
            reach(queue, edge.from(), -1, new Leg(start.edge(), start.edgeKm(), 0), offRoad);
        }
        while (!queue.isEmpty()) {
            Visit visit = queue.poll();
            if (visit.minutes() > minutes[visit.node()]) {
                continue; // a faster way was found after this was queued
            }
            for (Exit exit : network.exitsOf(visit.node())) {
                if (visit.minutes() + exit.minutes() < minutes[exit.toNode()]) {
                    reach(queue, exit.toNode(), visit.node(), exit.leg(), visit.minutes());
                }
            }
        }
    }

    private void reach(PriorityQueue<Visit> queue, int node, int from, Leg leg, double minutesBefore) {
        double arrival = minutesBefore + network.minutesOnEdge(leg.edge(), leg.km());
        if (arrival < minutes[node]) {
            minutes[node] = arrival;
            previousNode[node] = from;
            lastLeg[node] = leg;
            queue.add(new Visit(node, arrival));
        }
    }

    /** Driving minutes to a node, or infinity if it cannot be reached. */
    double minutesToNode(int node, VehicleType vehicle) {
        return minutes[node] / network.speedFactor(vehicle);
    }

    /** True if the node is where the drive starts, so no road is driven to reach it. */
    boolean startsAt(int node) {
        return previousNode[node] < 0 && lastLeg[node] != null && lastLeg[node].km() < SAME_PLACE_KM;
    }

    /** Driving minutes to a place, or infinity if it cannot be reached. */
    double minutesTo(SnappedPoint place, VehicleType vehicle) {
        return bestEnding(place).map(Ending::minutes).orElse(Double.POSITIVE_INFINITY) / network.speedFactor(vehicle);
    }

    /** Nodes passed on the fastest drive to a place, in driving order; empty if it cannot be reached. */
    List<Integer> nodesOnTheWayTo(SnappedPoint place) {
        return bestEnding(place).map(ending -> nodesUpTo(ending.lastNode())).orElse(List.of());
    }

    Optional<Route> routeTo(SnappedPoint place, VehicleType vehicle) {
        return bestEnding(place).map(ending -> {
            List<Leg> legs = legsUpTo(ending.lastNode());
            legs.add(ending.leg());
            return route(legs, place.original(), place.offRoadKm(), ending.minutes(), vehicle);
        });
    }

    /** Route to a node that can be reached. */
    Route routeToNode(int node, VehicleType vehicle) {
        return route(legsUpTo(node), network.nodes().get(node).location(), 0, minutes[node], vehicle);
    }

    private Optional<Ending> bestEnding(SnappedPoint place) {
        RoadEdge edge = network.edges().get(place.edge());
        List<Ending> endings = new ArrayList<>();
        endings.add(ending(edge.from(), new Leg(place.edge(), 0, place.edgeKm()), minutes[edge.from()], place));
        if (!edge.oneWay() || edge.km() - place.edgeKm() < SAME_PLACE_KM) {
            endings.add(ending(edge.to(), new Leg(place.edge(), edge.km(), place.edgeKm()), minutes[edge.to()], place));
        }
        // Start and end on the same road: it may be possible to drive straight there without passing a node.
        if (place.edge() == start.edge()
                && (!edge.oneWay() || place.edgeKm() >= start.edgeKm() - SAME_PLACE_KM)) {
            Leg direct = new Leg(place.edge(), start.edgeKm(), place.edgeKm());
            endings.add(ending(-1, direct, network.offRoadMinutes(start), place));
        }
        return endings.stream()
                .filter(ending -> Double.isFinite(ending.minutes()))
                .min((a, b) -> Double.compare(a.minutes(), b.minutes()));
    }

    private Ending ending(int lastNode, Leg leg, double minutesBefore, SnappedPoint place) {
        double total = minutesBefore + network.minutesOnEdge(leg.edge(), leg.km()) + network.offRoadMinutes(place);
        return new Ending(lastNode, leg, total);
    }

    private List<Integer> nodesUpTo(int lastNode) {
        List<Integer> passed = new ArrayList<>();
        for (int node = lastNode; node >= 0; node = previousNode[node]) {
            passed.add(node);
        }
        return passed.reversed();
    }

    private List<Leg> legsUpTo(int lastNode) {
        List<Leg> legs = new ArrayList<>();
        for (int node : nodesUpTo(lastNode)) {
            legs.add(lastLeg[node]);
        }
        return legs;
    }

    private Route route(List<Leg> legs, GeoPoint end, double endOffRoadKm, double totalMinutes, VehicleType vehicle) {
        List<GeoPoint> points = new ArrayList<>();
        points.add(start.original());
        double km = start.offRoadKm() + endOffRoadKm;
        for (Leg leg : legs) {
            network.shapeOf(leg).forEach(point -> addIfNew(points, point));
            km += leg.km();
        }
        addIfNew(points, end);
        if (points.size() == 1) {
            points.add(end); // start and end are the same place
        }
        return new Route(totalMinutes / network.speedFactor(vehicle), km, List.copyOf(points));
    }

    private static void addIfNew(List<GeoPoint> points, GeoPoint point) {
        if (!points.getLast().equals(point)) {
            points.add(point);
        }
    }
}
