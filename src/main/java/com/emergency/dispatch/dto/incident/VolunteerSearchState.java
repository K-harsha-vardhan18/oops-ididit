package com.emergency.dispatch.dto.incident;

/** What the reporter is told about the volunteers: always about the one who is, or will be, there first. */
public enum VolunteerSearchState {
    WAITING_FOR_LOCATION,
    SEARCHING,
    NONE_FOUND,
    ON_THE_WAY,
    ARRIVED
}
