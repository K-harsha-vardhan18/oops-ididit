package com.emergency.dispatch.sim;

import com.emergency.dispatch.routing.GeoPoint;
import com.emergency.dispatch.routing.OsmMapData;
import com.emergency.dispatch.routing.RoadEdge;
import com.emergency.dispatch.routing.RoadNode;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Check 1. Almost all of NH55 is mapped as two one-way carriageways with few links between them. This adds a
 * short two-way link from every junction on one carriageway to the nearest point of the other one.
 */
final class Nh55Crossings {

    private static final String ROAD = "NH55";
    /** The carriageways are about 10 to 20 metres apart. Anything farther is not the other carriageway. */
    private static final double MAX_GAP_KM = 0.05;

    /** A point where an edge must be cut to attach a link. */
    private record Cut(double share, int node, GeoPoint point) {
    }

    /** The nearest point on an edge. The share is counted along the drawn length. */
    private record Nearest(int edge, double share, GeoPoint point, double km) {
    }

    /** @param added number of links added */
    record Result(OsmMapData data, int added) {
    }

    private Nh55Crossings() {
    }

    static Result addTo(OsmMapData data) {
        List<RoadNode> nodes = new ArrayList<>(data.nodes());
        List<RoadEdge> links = new ArrayList<>();
        Map<Integer, List<Cut>> cuts = new HashMap<>();
        List<Set<Integer>> neighbours = neighbours(data);
        for (int node = 0; node < data.nodes().size(); node++) {
            if (neighbours.get(node).size() < 3 || !onCarriageway(data, node)) {
                continue;
            }
            Nearest other = otherCarriageway(data, node);
            if (other == null || alreadyLinked(data, node, other)) {
                continue;
            }
            int end = nodes.size();
            nodes.add(new RoadNode("added-crossing-" + (links.size() + 1), other.point()));
            cuts.computeIfAbsent(other.edge(), e -> new ArrayList<>()).add(new Cut(other.share(), end, other.point()));
            links.add(new RoadEdge(node, end, other.km(), "trunk", null, false,
                    List.of(data.nodes().get(node).location(), other.point())));
        }
        List<RoadEdge> edges = new ArrayList<>();
        for (int e = 0; e < data.edges().size(); e++) {
            edges.addAll(cut(data.edges().get(e), cuts.getOrDefault(e, List.of())));
        }
        edges.addAll(links);
        return new Result(new OsmMapData(nodes, edges, data.places(), data.roadMap()), links.size());
    }

    private static boolean isCarriageway(RoadEdge edge) {
        return ROAD.equals(edge.ref()) && edge.oneWay();
    }

    private static boolean onCarriageway(OsmMapData data, int node) {
        return data.edges().stream().anyMatch(e -> isCarriageway(e) && (e.from() == node || e.to() == node));
    }

    private static List<Set<Integer>> neighbours(OsmMapData data) {
        List<Set<Integer>> neighbours = new ArrayList<>();
        data.nodes().forEach(node -> neighbours.add(new HashSet<>()));
        for (RoadEdge edge : data.edges()) {
            neighbours.get(edge.from()).add(edge.to());
            neighbours.get(edge.to()).add(edge.from());
        }
        return neighbours;
    }

    /** True if a mapped road already joins the junction to the other carriageway at the same place. */
    private static boolean alreadyLinked(OsmMapData data, int node, Nearest other) {
        return data.edges().stream()
                .filter(edge -> !isCarriageway(edge) && (edge.from() == node || edge.to() == node))
                .map(edge -> edge.from() == node ? edge.to() : edge.from())
                .anyMatch(end -> onCarriageway(data, end)
                        && km(data.nodes().get(end).location(), other.point()) < MAX_GAP_KM);
    }

    /** The nearest carriageway that runs the opposite way, or null if there is none close by. */
    private static Nearest otherCarriageway(OsmMapData data, int node) {
        GeoPoint place = data.nodes().get(node).location();
        double[] heading = null;
        for (RoadEdge edge : data.edges()) {
            if (isCarriageway(edge) && (edge.from() == node || edge.to() == node)) {
                List<GeoPoint> line = edge.points();
                heading = edge.from() == node ? heading(line.get(0), line.get(1))
                        : heading(line.get(line.size() - 2), line.getLast());
                break;
            }
        }
        Nearest best = null;
        for (int e = 0; e < data.edges().size(); e++) {
            RoadEdge edge = data.edges().get(e);
            if (!isCarriageway(edge) || edge.from() == node || edge.to() == node) {
                continue;
            }
            Nearest nearest = nearestOppositePoint(e, edge.points(), place, heading);
            if (nearest != null && nearest.km() <= MAX_GAP_KM && (best == null || nearest.km() < best.km())) {
                best = nearest;
            }
        }
        return best;
    }

    private static Nearest nearestOppositePoint(int index, List<GeoPoint> line, GeoPoint place, double[] heading) {
        double total = 0;
        for (int i = 1; i < line.size(); i++) {
            total += km(line.get(i - 1), line.get(i));
        }
        Nearest best = null;
        double before = 0;
        for (int i = 1; i < line.size(); i++) {
            GeoPoint a = line.get(i - 1);
            GeoPoint b = line.get(i);
            double length = km(a, b);
            double[] ab = heading(a, b);
            double[] toPlace = heading(a, place);
            double squared = ab[0] * ab[0] + ab[1] * ab[1];
            if (squared > 0 && ab[0] * heading[0] + ab[1] * heading[1] < 0) {
                double share = Math.clamp((toPlace[0] * ab[0] + toPlace[1] * ab[1]) / squared, 0.0, 1.0);
                GeoPoint point = RoadPoints.between(a, b, share);
                double km = km(point, place);
                if (best == null || km < best.km()) {
                    best = new Nearest(index, (before + share * length) / total, point, km);
                }
            }
            before += length;
        }
        return best;
    }

    /** Direction from a to b on a flat map: east, then north. */
    private static double[] heading(GeoPoint a, GeoPoint b) {
        return new double[]{(b.longitude() - a.longitude()) * Math.cos(Math.toRadians(a.latitude())),
                b.latitude() - a.latitude()};
    }

    /** Cuts an edge into pieces. Every piece keeps its share of the real length. */
    private static List<RoadEdge> cut(RoadEdge edge, List<Cut> unsorted) {
        if (unsorted.isEmpty()) {
            return List.of(edge);
        }
        List<Cut> cuts = unsorted.stream().sorted(Comparator.comparingDouble(Cut::share)).toList();
        List<GeoPoint> line = edge.points();
        double total = 0;
        for (int i = 1; i < line.size(); i++) {
            total += km(line.get(i - 1), line.get(i));
        }
        List<RoadEdge> pieces = new ArrayList<>();
        int from = edge.from();
        double startShare = 0;
        List<GeoPoint> points = new ArrayList<>(List.of(line.getFirst()));
        int next = 0;
        double before = 0;
        for (int i = 1; i < line.size(); i++) {
            double endShare = (before + km(line.get(i - 1), line.get(i))) / total;
            while (next < cuts.size() && (cuts.get(next).share() <= endShare || i == line.size() - 1)) {
                Cut cut = cuts.get(next++);
                points.add(cut.point());
                pieces.add(piece(edge, from, cut.node(), cut.share() - startShare, points));
                from = cut.node();
                startShare = cut.share();
                points = new ArrayList<>(List.of(cut.point()));
            }
            points.add(line.get(i));
            before = endShare * total;
        }
        pieces.add(piece(edge, from, edge.to(), 1 - startShare, points));
        return pieces;
    }

    private static RoadEdge piece(RoadEdge edge, int from, int to, double share, List<GeoPoint> points) {
        return new RoadEdge(from, to, edge.km() * share, edge.roadClass(), edge.ref(), edge.oneWay(), points);
    }

    private static double km(GeoPoint a, GeoPoint b) {
        return RoadPoints.straightLineKm(a, b);
    }
}
