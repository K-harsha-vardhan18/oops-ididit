package com.emergency.dispatch.routing;

/** A road junction where the volunteer hands the victim to the ambulance. */
public record MeetingPoint(String nodeId, GeoPoint location, String label) {
}
