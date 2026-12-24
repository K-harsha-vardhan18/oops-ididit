package com.emergency.dispatch.routing;

import java.util.Optional;

/**
 * Driving time on the committed road network, using the assumed speeds in travel-speeds.yml.
 * Both the time and the distance include the straight line between each place and its nearest road.
 */
public class RoadTravelTimeService implements TravelTimeService {

    private final RoadNetwork network;

    public RoadTravelTimeService(RoadNetwork network) {
        this.network = network;
    }

    @Override
    public Optional<Route> route(GeoPoint from, GeoPoint to, VehicleType vehicle) {
        Optional<SnappedPoint> start = network.snap(from);
        Optional<SnappedPoint> end = network.snap(to);
        if (start.isEmpty() || end.isEmpty()) {
            return Optional.empty();
        }
        return network.drivesFrom(start.get()).routeTo(end.get(), vehicle);
    }
}
