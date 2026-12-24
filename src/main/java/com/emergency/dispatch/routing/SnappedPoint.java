package com.emergency.dispatch.routing;

/**
 * A place moved to the nearest point on a road.
 *
 * @param original  where the place really is
 * @param edge      index of the nearest road
 * @param edgeKm    how far along that road, measured from its "from" end
 * @param offRoadKm straight-line distance between the place and the road
 */
record SnappedPoint(GeoPoint original, int edge, double edgeKm, double offRoadKm) {
}
