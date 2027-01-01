package com.emergency.dispatch.exception;

/** Machine-readable reasons from section 7 of docs/INTERFACES.md. */
public final class ErrorCodes {

    public static final String CONFIRMATION_REQUIRED = "CONFIRMATION_REQUIRED";
    public static final String PIN_REQUIRED = "PIN_REQUIRED";
    public static final String LINK_NOT_FOUND = "LINK_NOT_FOUND";
    public static final String OFFER_EXPIRED = "OFFER_EXPIRED";
    public static final String OFFER_TAKEN = "OFFER_TAKEN";
    public static final String OFFER_CLOSED = "OFFER_CLOSED";
    public static final String NOT_THE_DRIVER = "NOT_THE_DRIVER";
    public static final String INCIDENT_CLOSED = "INCIDENT_CLOSED";
    public static final String MEET_BLOCKED = "MEET_BLOCKED";
    public static final String NO_LOCATION = "NO_LOCATION";
    public static final String NOTICE_OUTDATED = "NOTICE_OUTDATED";
    public static final String SMS_NOT_UNDERSTOOD = "SMS_NOT_UNDERSTOOD";

    private ErrorCodes() {
    }
}
