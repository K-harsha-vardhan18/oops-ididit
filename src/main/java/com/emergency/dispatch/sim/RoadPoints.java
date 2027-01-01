package com.emergency.dispatch.sim;

import com.emergency.dispatch.routing.GeoPoint;
import com.emergency.dispatch.routing.RoadEdge;
import com.emergency.dispatch.util.HaversineUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Picks random points on roads. Every kilometre of road is equally likely. */
class RoadPoints {

    record RoadPoint(RoadEdge road, GeoPoint place) {
    }

    private final List<RoadEdge> roads;
    private final double[] endKm; // total length up to and including each road

    RoadPoints(List<RoadEdge> roads) {
        this.roads = List.copyOf(roads);
        endKm = new double[roads.size()];
        double total = 0;
        for (int i = 0; i < endKm.length; i++) {
            total += roads.get(i).km();
            endKm[i] = total;
        }
    }

    double totalKm() {
        return endKm[endKm.length - 1];
    }

    RoadPoint pick(Random random) {
        double km = random.nextDouble() * totalKm();
        int i = 0;
        while (i < endKm.length - 1 && endKm[i] <= km) {
            i++;
        }
        RoadEdge road = roads.get(i);
        double kmAlong = km - (endKm[i] - road.km());
        return new RoadPoint(road, pointAt(road.points(), kmAlong / road.km()));
    }

    /** The point at a share (0 to 1) of the drawn length of a line. */
    static GeoPoint pointAt(List<GeoPoint> line, double share) {
        List<Double> lengths = new ArrayList<>();
        double total = 0;
        for (int i = 1; i < line.size(); i++) {
            double length = straightLineKm(line.get(i - 1), line.get(i));
            lengths.add(length);
            total += length;
        }
        double left = share * total;
        int i = 0;
        while (i < lengths.size() - 1 && lengths.get(i) <= left) {
            left -= lengths.get(i);
            i++;
        }
        double length = lengths.get(i);
        return between(line.get(i), line.get(i + 1), length == 0 ? 0 : Math.clamp(left / length, 0.0, 1.0));
    }

    static GeoPoint between(GeoPoint a, GeoPoint b, double share) {
        return new GeoPoint(a.latitude() + share * (b.latitude() - a.latitude()),
                a.longitude() + share * (b.longitude() - a.longitude()));
    }

    static double straightLineKm(GeoPoint a, GeoPoint b) {
        return HaversineUtil.distanceInKm(a.latitude(), a.longitude(), b.latitude(), b.longitude());
    }
}
