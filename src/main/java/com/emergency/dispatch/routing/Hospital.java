package com.emergency.dispatch.routing;

/** A hospital from OpenStreetMap. The map does not say what it can treat. */
public record Hospital(String id, String name, GeoPoint location) {
}
