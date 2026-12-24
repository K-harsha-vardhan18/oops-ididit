package com.emergency.dispatch.routing;

/** Why the calculation does not suggest Meet. */
public enum NotSuggestedReason {
    NO_VOLUNTEER,
    NOT_TRANSPORTER,
    NO_ROUTE,
    VOLUNTEER_NOT_BEFORE_AMBULANCE,
    GAIN_TOO_SMALL,
    HOSPITAL_LATER
}
