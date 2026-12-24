package com.emergency.dispatch.routing;

import org.springframework.stereotype.Component;

import java.util.List;

/** STUB for step S1: calculates Wait only and never suggests Meet. P2 replaces it. */
@Component
public class StubRendezvousService implements RendezvousService {

    private final TravelTimeService travelTimeService;

    public StubRendezvousService(TravelTimeService travelTimeService) {
        this.travelTimeService = travelTimeService;
    }

    @Override
    public RendezvousResult compare(RendezvousInput input) {
        Hospital hospital = input.hospitals().getFirst();
        Route toCrash = travelTimeService.route(input.ambulance(), input.crash(), VehicleType.AMBULANCE).orElseThrow();
        Route toHospital = travelTimeService.route(input.crash(), hospital.location(), VehicleType.AMBULANCE).orElseThrow();
        double contact = input.timings().dispatchDelay() + toCrash.minutes();
        double atHospital = contact + input.timings().loading() + toHospital.minutes();
        CareOption wait = new CareOption(contact, contact, atHospital, hospital, null, List.of(), toCrash.points());
        return new RendezvousResult(wait, null, null, false, List.of(NotSuggestedReason.NO_ROUTE));
    }
}
