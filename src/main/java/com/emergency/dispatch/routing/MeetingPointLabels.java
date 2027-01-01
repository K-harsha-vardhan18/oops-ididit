package com.emergency.dispatch.routing;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Describes a junction in words, for example "NH55 junction, about 3 km south-east of Charamal".
 * Road numbers and place names come only from the map data.
 */
public class MeetingPointLabels {

    private static final double NEAR_KM = 1;
    private static final String[] DIRECTIONS =
            {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};

    private final RoadNetwork network;
    private final List<Place> places;

    public MeetingPointLabels(RoadNetwork network, List<Place> places) {
        this.network = network;
        this.places = List.copyOf(places);
    }

    String labelFor(int node) {
        GeoPoint point = network.nodes().get(node).location();
        String road = network.refsAt(node).isEmpty()
                ? "Road junction" : String.join("/", network.refsAt(node)) + " junction";
        return places.stream()
                .min(Comparator.comparingDouble(place -> RoadNetwork.straightLineKm(place.location(), point)))
                .map(place -> road + position(place, point))
                .orElseGet(() -> String.format(Locale.ROOT, "%s at %.4f, %.4f",
                        road, point.latitude(), point.longitude()));
    }

    private static String position(Place place, GeoPoint point) {
        double km = RoadNetwork.straightLineKm(place.location(), point);
        if (km < NEAR_KM) {
            return " near " + place.name();
        }
        double north = point.latitude() - place.location().latitude();
        double east = (point.longitude() - place.location().longitude()) * Math.cos(Math.toRadians(point.latitude()));
        int eighth = (int) Math.round(Math.toDegrees(Math.atan2(east, north)) / 45);
        return String.format(Locale.ROOT, ", about %d km %s of %s",
                Math.round(km), DIRECTIONS[Math.floorMod(eighth, 8)], place.name());
    }
}
