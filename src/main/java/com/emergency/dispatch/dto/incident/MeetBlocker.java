package com.emergency.dispatch.dto.incident;

/** Hard rules that disable the Meet button. If any applies, sending Meet is refused. */
public enum MeetBlocker {
    INCIDENT_CLOSED,
    NO_VOLUNTEER,
    NOT_VERIFIED,
    NOT_TRANSPORTER,
    VOLUNTEER_NOT_ARRIVED,
    TRAPPED,
    TRAPPED_NOT_ANSWERED,
    NO_MEETING_POINT
}
