package com.emergency.dispatch.routing;

import java.util.List;

/** A driving route. The points include both ends. */
public record Route(double minutes, double kilometres, List<GeoPoint> points) {
}
