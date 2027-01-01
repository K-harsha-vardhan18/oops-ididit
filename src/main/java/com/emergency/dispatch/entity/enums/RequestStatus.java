package com.emergency.dispatch.entity.enums;

/** State of an incident. UNASSIGNED means nobody has accepted yet; it is retried. */
public enum RequestStatus {
    CREATED,
    ASSIGNED,
    COMPLETED,
    UNASSIGNED,
    CANCELLED
}
