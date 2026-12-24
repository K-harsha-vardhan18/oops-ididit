package com.emergency.dispatch.routing;

import java.util.Optional;

/** Driving time by road. Lead-owned interface; P2 provides the real implementation. */
public interface TravelTimeService {

    /** @return the fastest route, or empty if the two places are not connected by road */
    Optional<Route> route(GeoPoint from, GeoPoint to, VehicleType vehicle);
}
