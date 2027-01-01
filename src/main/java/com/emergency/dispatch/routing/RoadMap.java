package com.emergency.dispatch.routing;

import java.util.List;

/** Everything the pages need to draw the area without an internet map. */
public record RoadMap(GeoPoint southWest,
                      GeoPoint northEast,
                      List<RoadLine> roads,
                      List<Hospital> hospitals,
                      List<AmbulanceBase> ambulanceBases,
                      String attribution) {
}
