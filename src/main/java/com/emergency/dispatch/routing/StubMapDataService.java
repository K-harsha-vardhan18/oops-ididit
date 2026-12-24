package com.emergency.dispatch.routing;

import org.springframework.stereotype.Component;

import java.util.List;

/** STUB for step S1: a tiny hand-typed map. P2 replaces it with the committed OpenStreetMap data. */
@Component
public class StubMapDataService implements MapDataService {

    @Override
    public RoadMap roadMap() {
        return new RoadMap(
                new GeoPoint(20.90, 84.10),
                new GeoPoint(21.25, 84.75),
                List.of(),
                List.of(new Hospital("stub-1", "Govt Hospital, Rairakhol", new GeoPoint(21.071, 84.341))),
                List.of(new AmbulanceBase("base-1", "Demo base A (made up)", new GeoPoint(21.071, 84.341))),
                "Map data from OpenStreetMap contributors, ODbL");
    }
}
