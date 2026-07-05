package com.emergency.dispatch.config;

import com.emergency.dispatch.entity.enums.AssignmentStatus;

import java.util.Set;

public final class DispatchConstants {

    public static final Set<AssignmentStatus> ACTIVE_ASSIGNMENT_STATUSES = Set.of(
            AssignmentStatus.ASSIGNED,
            AssignmentStatus.ACCEPTED
    );

    private DispatchConstants() {
    }
}
