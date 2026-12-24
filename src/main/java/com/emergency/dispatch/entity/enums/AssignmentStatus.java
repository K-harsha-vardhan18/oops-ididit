package com.emergency.dispatch.entity.enums;

/** State of one offer. ASSIGNED means offered and waiting for an answer. */
public enum AssignmentStatus {
    ASSIGNED,
    ACCEPTED,
    COMPLETED,
    REJECTED,
    EXPIRED,
    CANCELLED
}
