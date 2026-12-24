package com.emergency.dispatch.sim;

import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.routing.AmbulanceBase;
import com.emergency.dispatch.routing.CareTimings;
import com.emergency.dispatch.routing.RendezvousInput;
import com.emergency.dispatch.routing.RendezvousResult;
import com.emergency.dispatch.routing.GeoPoint;
import com.emergency.dispatch.routing.Route;
import com.emergency.dispatch.routing.VehicleType;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/** Works out what happens after each crash, on one map. Crashes do not affect each other. */
class CrashSimulator {

    static final String NO_BASE = "no road route from any ambulance base";
    static final String NO_HOSPITAL = "no road route to any hospital";

    private final SimMap map;
    private final CareTimings timings;
    private final double offerMinutes;

    CrashSimulator(SimMap map, CareTimings timings, double offerMinutes) {
        this.map = map;
        this.timings = timings;
        this.offerMinutes = offerMinutes;
    }

    /** @return one list per scenario, in the same order, each with one result per crash in crash order */
    List<List<CrashResult>> run(List<Crash> crashes, List<Scenario> scenarios) {
        // Crashes are shared out over the processor cores. The order of the results stays fixed.
        List<List<CrashResult>> byCrash = crashes.parallelStream().map(crash -> simulate(crash, scenarios)).toList();
        return IntStream.range(0, scenarios.size())
                .mapToObj(i -> byCrash.stream().map(results -> results.get(i)).toList())
                .toList();
    }

    private List<CrashResult> simulate(Crash crash, List<Scenario> scenarios) {
        AmbulanceBase base = map.places().ambulanceBases().stream()
                .min(Comparator.comparingDouble(b -> minutes(b.location(), crash.place(), VehicleType.AMBULANCE)))
                .orElseThrow();
        double ambulanceDrive = minutes(base.location(), crash.place(), VehicleType.AMBULANCE);
        if (Double.isInfinite(ambulanceDrive)) {
            return scenarios.stream().map(scenario -> CrashResult.leftOut(crash, NO_BASE)).toList();
        }
        int needed = scenarios.stream().mapToInt(Scenario::volunteers).max().orElseThrow();
        double[] drives = crash.volunteers().stream().limit(needed)
                .mapToDouble(volunteer -> minutes(volunteer.place(), crash.place(), VehicleType.VOLUNTEER)).toArray();
        return scenarios.stream().map(scenario -> simulate(crash, scenario, base, ambulanceDrive, drives)).toList();
    }

    private CrashResult simulate(Crash crash, Scenario scenario, AmbulanceBase base, double ambulanceDrive,
                                 double[] drives) {
        double dispatchDelay = timings.dispatchDelay() + scenario.extraDelay();
        double ambulanceArrival = dispatchDelay + ambulanceDrive;
        OfferRound.Outcome offers = OfferRound.run(crash.volunteers().subList(0, scenario.volunteers()), drives,
                timings.volunteerResponseDelay(), ambulanceArrival);
        SimVolunteer volunteer = offers.volunteer() < 0 ? null : crash.volunteers().get(offers.volunteer());
        double responseDelay = timings.volunteerResponseDelay() + offers.unanswered() * offerMinutes;
        CareTimings delays = new CareTimings(dispatchDelay, responseDelay, timings.decisionDelay(),
                timings.loading(), timings.transfer(), timings.minContactGain());

        RendezvousResult result = map.rendezvous().compare(new RendezvousInput(crash.place(),
                volunteer == null ? null : volunteer.place(), volunteer == null ? null : volunteer.tier(),
                base.location(), map.places().hospitals(), delays));
        if (result.waitOption() == null) {
            return CrashResult.leftOut(crash, NO_HOSPITAL);
        }
        Times wait = Times.of(result.waitOption());
        Double volunteerArrival = volunteer == null || Double.isInfinite(drives[offers.volunteer()])
                ? null : Double.valueOf(responseDelay + drives[offers.volunteer()]);
        boolean transporter = volunteer != null && volunteer.tier() == Tier.TRANSPORTER;
        boolean suggested = result.meetSuggested();
        return new CrashResult(crash, null, base.name(), offers.unanswered(),
                volunteer == null ? null : volunteer.tier(), volunteerArrival, ambulanceArrival,
                group(suggested, transporter, volunteerArrival, ambulanceArrival), result.reasons(),
                wait,
                suggested ? Times.of(result.meet()) : wait,
                transporter && result.direct() != null ? Times.of(result.direct()) : wait,
                new Times(ambulanceArrival, wait.contact(), wait.hospital()),
                suggested ? result.meet().meetingPoint() : null,
                suggested ? MeetingCheck.of(map.travel(), delays, base.location(), crash.place(),
                        result.meet().meetingPoint().location(), volunteerArrival) : null);
    }

    static Group group(boolean suggested, boolean transporter, Double volunteerArrival, double ambulanceArrival) {
        if (suggested) {
            return Group.MEET_SUGGESTED;
        }
        if (volunteerArrival == null || volunteerArrival >= ambulanceArrival) {
            return Group.NO_VOLUNTEER_COULD_HELP;
        }
        return transporter ? Group.MEET_NO_BETTER : Group.VOLUNTEER_MAY_NOT_DRIVE;
    }

    private double minutes(GeoPoint from, GeoPoint to, VehicleType vehicle) {
        return map.travel().route(from, to, vehicle).map(Route::minutes).orElse(Double.POSITIVE_INFINITY);
    }
}
