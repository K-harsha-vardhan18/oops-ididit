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
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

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

    /**
     * Who accepted, after how many unanswered offers in their own search.
     *
     * @param volunteer  index of the volunteer whose times Meet and Direct use: the driver if there is one, or -1
     * @param other      index of the second volunteer, or -1
     * @param unanswered all offers that ran out
     */
    private record Accepted(int volunteer, int after, int other, int otherAfter, int unanswered) {
    }

    private static Accepted ask(Scenario scenario, List<SimVolunteer> volunteers, double[] drives,
                                double responseDelay, double ambulanceArrival) {
        if (scenario.order() == AskingOrder.ONE_AT_A_TIME) {
            OfferRound.Outcome one = OfferRound.run(volunteers, drives, responseDelay, ambulanceArrival);
            return new Accepted(one.volunteer(), one.unanswered(), -1, 0, one.unanswered());
        }
        TwoSearches.Outcome two = TwoSearches.run(volunteers, drives, responseDelay, ambulanceArrival);
        if (two.driver() < 0) {
            return new Accepted(two.nearest(), two.nearestAfter(), -1, 0, two.unanswered());
        }
        return new Accepted(two.driver(), two.driverAfter(), two.nearest() == two.driver() ? -1 : two.nearest(),
                two.nearestAfter(), two.unanswered());
    }

    private CrashResult simulate(Crash crash, Scenario scenario, AmbulanceBase base, double ambulanceDrive,
                                 double[] drives) {
        double dispatchDelay = timings.dispatchDelay() + scenario.extraDelay();
        double ambulanceArrival = dispatchDelay + ambulanceDrive;
        Accepted accepted = ask(scenario, crash.volunteers().subList(0, scenario.volunteers()), drives,
                timings.volunteerResponseDelay(), ambulanceArrival);
        SimVolunteer volunteer = accepted.volunteer() < 0 ? null : crash.volunteers().get(accepted.volunteer());
        double responseDelay = timings.volunteerResponseDelay() + accepted.after() * offerMinutes;
        CareTimings delays = new CareTimings(dispatchDelay, responseDelay, timings.decisionDelay(),
                timings.loading(), timings.transfer(), timings.minContactGain());

        RendezvousResult result = map.rendezvous().compare(new RendezvousInput(crash.place(),
                volunteer == null ? null : volunteer.place(), volunteer == null ? null : volunteer.tier(),
                base.location(), map.places().hospitals(), delays));
        if (result.waitOption() == null) {
            return CrashResult.leftOut(crash, NO_HOSPITAL);
        }
        Double volunteerArrival = arrival(accepted.volunteer(), accepted.after(), drives);
        Double otherArrival = arrival(accepted.other(), accepted.otherAfter(), drives);
        // The app's calculation knows only one volunteer. The second one can only make the first help sooner.
        Times wait = Times.of(result.waitOption()).withHelperAt(otherArrival);
        boolean transporter = volunteer != null && volunteer.tier() == Tier.TRANSPORTER;
        boolean driverBeatsAmbulance = transporter && volunteerArrival != null && volunteerArrival < ambulanceArrival;
        Double firstArrival = Stream.of(Optional.ofNullable(volunteerArrival), Optional.ofNullable(otherArrival))
                .flatMap(Optional::stream).min(Comparator.naturalOrder()).orElse(null);
        boolean suggested = result.meetSuggested();
        return new CrashResult(crash, null, base.name(), accepted.unanswered(),
                volunteer == null ? null : volunteer.tier(), volunteerArrival,
                accepted.other() < 0 ? null : crash.volunteers().get(accepted.other()).tier(), otherArrival,
                ambulanceArrival, group(suggested, driverBeatsAmbulance, firstArrival, ambulanceArrival), result.reasons(),
                wait,
                suggested ? Times.of(result.meet()).withHelperAt(otherArrival) : wait,
                transporter && result.direct() != null ? Times.of(result.direct()).withHelperAt(otherArrival) : wait,
                new Times(ambulanceArrival, wait.contact(), wait.hospital()),
                suggested ? result.meet().meetingPoint() : null,
                suggested ? MeetingCheck.of(map.travel(), delays, base.location(), crash.place(),
                        result.meet().meetingPoint().location(), volunteerArrival) : null);
    }

    /** @return minutes after the report, or null without a volunteer or a road */
    private Double arrival(int volunteer, int unanswered, double[] drives) {
        return volunteer < 0 || Double.isInfinite(drives[volunteer]) ? null
                : Double.valueOf(timings.volunteerResponseDelay() + unanswered * offerMinutes + drives[volunteer]);
    }

    /**
     * @param driverBeatsAmbulance a transporter arrives before the ambulance
     * @param firstArrival  of any volunteer, or null if there is none
     */
    static Group group(boolean suggested, boolean driverBeatsAmbulance, Double firstArrival, double ambulanceArrival) {
        if (suggested) {
            return Group.MEET_SUGGESTED;
        }
        if (firstArrival == null || firstArrival >= ambulanceArrival) {
            return Group.NO_VOLUNTEER_COULD_HELP;
        }
        return driverBeatsAmbulance ? Group.MEET_NO_BETTER : Group.VOLUNTEER_MAY_NOT_DRIVE;
    }

    private double minutes(GeoPoint from, GeoPoint to, VehicleType vehicle) {
        return map.travel().route(from, to, vehicle).map(Route::minutes).orElse(Double.POSITIVE_INFINITY);
    }
}
