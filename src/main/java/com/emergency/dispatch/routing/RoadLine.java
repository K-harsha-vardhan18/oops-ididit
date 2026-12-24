package com.emergency.dispatch.routing;

import java.util.List;

/**
 * One road, for drawing on the map.
 *
 * @param roadClass OpenStreetMap highway value, for example trunk
 * @param ref       road number such as NH55, or null
 */
public record RoadLine(String roadClass, String ref, List<GeoPoint> points) {
}
