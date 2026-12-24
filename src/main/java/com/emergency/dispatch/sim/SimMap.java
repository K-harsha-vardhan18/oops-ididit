package com.emergency.dispatch.sim;

import com.emergency.dispatch.routing.MeetingPointLabels;
import com.emergency.dispatch.routing.OsmMapData;
import com.emergency.dispatch.routing.RendezvousService;
import com.emergency.dispatch.routing.RoadMap;
import com.emergency.dispatch.routing.RoadNetwork;
import com.emergency.dispatch.routing.RoadRendezvousService;
import com.emergency.dispatch.routing.RoadTravelTimeService;
import com.emergency.dispatch.routing.TravelSpeeds;
import com.emergency.dispatch.routing.TravelTimeService;

/** A road map with the app's own calculations on it. */
record SimMap(TravelTimeService travel, RendezvousService rendezvous, RoadMap places) {

    /** For the checks: the same calculations on a changed road network or with changed speeds. */
    static SimMap of(OsmMapData data, TravelSpeeds speeds) {
        RoadNetwork network = new RoadNetwork(data.nodes(), data.edges(), speeds);
        return new SimMap(new RoadTravelTimeService(network),
                new RoadRendezvousService(network, new MeetingPointLabels(network, data.places())), data.roadMap());
    }
}
