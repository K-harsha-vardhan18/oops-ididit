package com.emergency.dispatch.sim;

import com.emergency.dispatch.routing.CareTimings;
import com.emergency.dispatch.routing.GeoPoint;
import com.emergency.dispatch.routing.Route;
import com.emergency.dispatch.routing.TravelTimeService;
import com.emergency.dispatch.routing.VehicleType;

import java.util.List;

/**
 * Check 3. The calculation lets the ambulance head for the meeting point from the start. In real life it
 * drives towards the crash until the dispatcher decides, and by then it may have passed the meeting
 * point or taken a road that does not lead there.
 *
 * @param passedOrMissed the ambulance can no longer be at the meeting point when the calculation says
 * @param realContact    paramedic contact if it goes to the same meeting point from where it is at the decision
 */
record MeetingCheck(boolean passedOrMissed, double realContact) {

    /** One second, in minutes. Smaller differences are rounding. */
    static final double ONE_SECOND = 1.0 / 60;

    /** @param timings the delays of this crash, including unanswered offers and any extra ambulance delay */
    static MeetingCheck of(TravelTimeService travel, CareTimings timings, GeoPoint base, GeoPoint crash,
                           GeoPoint meetingPoint, double volunteerArrival) {
        double decision = volunteerArrival + timings.decisionDelay();
        double plannedArrival = timings.dispatchDelay() + minutes(travel, base, meetingPoint, VehicleType.AMBULANCE);
        double driven = decision - timings.dispatchDelay();
        double realArrival = plannedArrival;
        if (driven > 0) {
            GeoPoint position = positionAfter(travel, base, crash, driven);
            realArrival = decision + minutes(travel, position, meetingPoint, VehicleType.AMBULANCE);
        }
        double volunteerThere = decision + timings.loading()
                + minutes(travel, crash, meetingPoint, VehicleType.VOLUNTEER);
        return new MeetingCheck(realArrival > plannedArrival + ONE_SECOND, Math.max(volunteerThere, realArrival));
    }

    /** Where the ambulance is after driving this long from its base towards the crash. */
    static GeoPoint positionAfter(TravelTimeService travel, GeoPoint base, GeoPoint crash, double minutes) {
        Route route = travel.route(base, crash, VehicleType.AMBULANCE).orElseThrow();
        List<GeoPoint> points = route.points();
        if (minutes >= route.minutes()) {
            return points.getLast();
        }
        // Part of a fastest route is itself a fastest route, so the time to each point only grows.
        int before = 0;
        int after = points.size() - 1;
        while (after - before > 1) {
            int middle = (before + after) / 2;
            if (minutes(travel, base, points.get(middle), VehicleType.AMBULANCE) <= minutes) {
                before = middle;
            } else {
                after = middle;
            }
        }
        double start = before == 0 ? 0 : minutes(travel, base, points.get(before), VehicleType.AMBULANCE);
        double end = after == points.size() - 1
                ? route.minutes() : minutes(travel, base, points.get(after), VehicleType.AMBULANCE);
        double share = end <= start ? 0 : Math.clamp((minutes - start) / (end - start), 0.0, 1.0);
        return RoadPoints.between(points.get(before), points.get(after), share);
    }

    private static double minutes(TravelTimeService travel, GeoPoint from, GeoPoint to, VehicleType vehicle) {
        return travel.route(from, to, vehicle).orElseThrow().minutes();
    }
}
