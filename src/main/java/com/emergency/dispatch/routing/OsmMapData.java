package com.emergency.dispatch.routing;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;

/**
 * The committed files in data/map/, read once at startup. See data/map/README.md for where they come from.
 *
 * @param nodes  junctions and road ends
 * @param places town and village names, used to describe meeting points
 */
public record OsmMapData(List<RoadNode> nodes, List<RoadEdge> edges, List<Place> places, RoadMap roadMap) {

    // These records match the JSON files.
    private record BoundingBox(double south, double west, double north, double east) {
    }

    private record About(String attribution, BoundingBox boundingBox) {
    }

    private record Point(String id, String name, double latitude, double longitude) {
        GeoPoint location() {
            return new GeoPoint(latitude, longitude);
        }
    }

    private record Edge(int from, int to, double km, String roadClass, String ref, boolean oneWay,
                        List<double[]> points) {
        RoadEdge toRoadEdge() {
            return new RoadEdge(from, to, km, roadClass, ref, oneWay,
                    points.stream().map(point -> new GeoPoint(point[0], point[1])).toList());
        }
    }

    private record RoadsFile(About about, List<Point> nodes, List<Edge> edges) {
    }

    private record HospitalsFile(List<Point> hospitals) {
    }

    private record PlacesFile(List<Point> places) {
    }

    private record BasesFile(List<Point> bases) {
    }

    public static OsmMapData load() {
        RoadsFile roads = read("roads.json", RoadsFile.class);
        List<RoadEdge> edges = roads.edges().stream().map(Edge::toRoadEdge).toList();
        BoundingBox box = roads.about().boundingBox();
        RoadMap roadMap = new RoadMap(
                new GeoPoint(box.south(), box.west()),
                new GeoPoint(box.north(), box.east()),
                edges.stream().map(edge -> new RoadLine(edge.roadClass(), edge.ref(), edge.points())).toList(),
                read("hospitals.json", HospitalsFile.class).hospitals().stream()
                        .map(point -> new Hospital(point.id(), point.name(), point.location())).toList(),
                read("ambulance-bases.json", BasesFile.class).bases().stream()
                        .map(point -> new AmbulanceBase(point.id(), point.name(), point.location())).toList(),
                roads.about().attribution());
        return new OsmMapData(
                roads.nodes().stream().map(point -> new RoadNode(point.id(), point.location())).toList(),
                edges,
                read("places.json", PlacesFile.class).places().stream()
                        .map(point -> new Place(point.name(), point.location())).toList(),
                roadMap);
    }

    private static <T> T read(String file, Class<T> type) {
        ObjectMapper mapper = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        try (InputStream in = OsmMapData.class.getResourceAsStream("/map/" + file)) {
            if (in == null) {
                throw new IllegalStateException("Map file missing: data/map/" + file);
            }
            return mapper.readValue(in, type);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read data/map/" + file, e);
        }
    }
}
