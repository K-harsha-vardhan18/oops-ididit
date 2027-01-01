package com.emergency.dispatch.routing;

/** A town or village name from OpenStreetMap. */
public record Place(String name, GeoPoint location) {
}
