package com.emergency.dispatch.controller;

import com.emergency.dispatch.routing.MapDataService;
import com.emergency.dispatch.routing.RoadMap;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public map data, so pages can draw the area without an internet map. Holds no incident data. */
@RestController
@RequestMapping("/public/map")
@RequiredArgsConstructor
public class MapController {

    private final MapDataService mapDataService;

    @GetMapping
    public RoadMap map() {
        return mapDataService.roadMap();
    }
}
