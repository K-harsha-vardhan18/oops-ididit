package com.emergency.dispatch.routing;

/** A junction or a road end in the road network. */
public record RoadNode(String id, GeoPoint location) {
}
