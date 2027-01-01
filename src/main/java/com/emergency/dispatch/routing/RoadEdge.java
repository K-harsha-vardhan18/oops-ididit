package com.emergency.dispatch.routing;

import java.util.List;

/**
 * A stretch of road between two nodes.
 *
 * @param from   index of the first node in the node list
 * @param to     index of the last node
 * @param ref    road number such as NH55, or null
 * @param oneWay true if it can only be driven from "from" to "to"
 * @param points shape of the road, including both ends
 */
public record RoadEdge(int from, int to, double km, String roadClass, String ref, boolean oneWay,
                       List<GeoPoint> points) {

    public RoadEdge {
        points = List.copyOf(points);
        if (points.size() < 2) {
            throw new IllegalArgumentException("A road needs at least two points");
        }
    }
}
