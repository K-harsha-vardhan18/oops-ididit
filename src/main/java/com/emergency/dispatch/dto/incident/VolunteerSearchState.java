package com.emergency.dispatch.dto.incident;

/** What the reporter is told about the volunteer. */
public enum VolunteerSearchState {
    WAITING_FOR_LOCATION,
    SEARCHING,
    NONE_FOUND,
    ON_THE_WAY,
    ARRIVED
}
