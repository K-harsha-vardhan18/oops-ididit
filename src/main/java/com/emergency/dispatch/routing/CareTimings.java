package com.emergency.dispatch.routing;

import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Delays used to compare Wait, Meet and Direct, in minutes. All are ASSUMPTIONS, not measurements.
 *
 * @param dispatchDelay          from the report until the ambulance starts driving
 * @param volunteerResponseDelay from the report until the volunteer starts driving
 * @param decisionDelay          from the volunteer's arrival until the dispatcher's instruction is received
 * @param loading                getting the victim into a vehicle at the crash (volunteer or ambulance)
 * @param transfer               moving the victim from the volunteer's vehicle into the ambulance
 * @param minContactGain         Meet is suggested only if paramedic contact is at least this much earlier
 */
public record CareTimings(@DefaultValue("3") double dispatchDelay,
                          @DefaultValue("2") double volunteerResponseDelay,
                          @DefaultValue("2") double decisionDelay,
                          @DefaultValue("3") double loading,
                          @DefaultValue("3") double transfer,
                          @DefaultValue("5") double minContactGain) {
}
