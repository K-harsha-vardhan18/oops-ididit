package com.emergency.dispatch.routing;

import com.emergency.dispatch.util.HaversineUtil;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/** STUB for step S1: straight line at a flat speed. P2 replaces this with real road routing. */
@Component
public class StraightLineTravelTimeService implements TravelTimeService {

    private static final double DETOUR_FACTOR = 1.3;
    private static final double SPEED_KMH = 35;

    @Override
    public Optional<Route> route(GeoPoint from, GeoPoint to, VehicleType vehicle) {
        double km = DETOUR_FACTOR * HaversineUtil.distanceInKm(
                from.latitude(), from.longitude(), to.latitude(), to.longitude());
        return Optional.of(new Route(km / SPEED_KMH * 60, km, List.of(from, to)));
    }
}
