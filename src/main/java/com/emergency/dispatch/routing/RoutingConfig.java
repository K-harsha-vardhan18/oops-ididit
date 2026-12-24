package com.emergency.dispatch.routing;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Builds the map, routing and rendezvous services. It needs no web server or database, so the
 * simulator can start this class alone and use exactly the same calculation as the app.
 */
@Configuration
@EnableConfigurationProperties(TravelSpeeds.class)
public class RoutingConfig {

    @Bean
    public OsmMapData osmMapData() {
        return OsmMapData.load();
    }

    @Bean
    public RoadNetwork roadNetwork(OsmMapData data, TravelSpeeds speeds) {
        return new RoadNetwork(data.nodes(), data.edges(), speeds);
    }

    @Bean
    public MapDataService mapDataService(OsmMapData data) {
        return data::roadMap;
    }

    @Bean
    public TravelTimeService travelTimeService(RoadNetwork network) {
        return new RoadTravelTimeService(network);
    }

    @Bean
    public RendezvousService rendezvousService(RoadNetwork network, OsmMapData data) {
        return new RoadRendezvousService(network, new MeetingPointLabels(network, data.places()));
    }
}
