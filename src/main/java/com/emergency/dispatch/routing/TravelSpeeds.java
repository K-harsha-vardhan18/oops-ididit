package com.emergency.dispatch.routing;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

/**
 * Driving speeds from travel-speeds.yml. All of them are ASSUMPTIONS, not measurements.
 *
 * @param speeds        km/h by OpenStreetMap road class
 * @param vehicleFactor multiplies every speed, by who is driving
 * @param offRoadSpeed  km/h for the straight line between a place and the nearest mapped road
 * @param maxOffRoadKm  a place farther than this from any mapped road counts as not reachable
 */
@ConfigurationProperties("travel")
public record TravelSpeeds(Map<String, Double> speeds,
                           Map<VehicleType, Double> vehicleFactor,
                           double offRoadSpeed,
                           double maxOffRoadKm) {

    /** Stops the app at startup if a setting is missing, instead of giving wrong times later. */
    public TravelSpeeds {
        if (speeds == null || vehicleFactor == null) {
            throw new IllegalArgumentException("travel.speeds and travel.vehicle-factor are required");
        }
        speeds = Map.copyOf(speeds);
        vehicleFactor = Map.copyOf(vehicleFactor);
        speeds.values().forEach(TravelSpeeds::requirePositive);
        for (VehicleType vehicle : VehicleType.values()) {
            requirePositive(vehicleFactor.getOrDefault(vehicle, 0.0));
        }
        requirePositive(offRoadSpeed);
        requirePositive(maxOffRoadKm);
    }

    /** Speed before the vehicle factor. A link road uses the speed of its main class. */
    double kmh(String roadClass) {
        Double speed = speeds.get(roadClass.replace("_link", ""));
        if (speed == null) {
            throw new IllegalArgumentException("No speed for road class " + roadClass + " in travel-speeds.yml");
        }
        return speed;
    }

    private static void requirePositive(double value) {
        if (!(value > 0)) {
            throw new IllegalArgumentException("Every value in travel-speeds.yml must be above zero");
        }
    }
}
