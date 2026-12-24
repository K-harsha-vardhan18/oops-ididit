package com.emergency.dispatch.dto.incident;

import com.emergency.dispatch.entity.enums.IncidentSource;
import com.emergency.dispatch.entity.enums.InstructionType;
import com.emergency.dispatch.entity.enums.RequestStatus;
import com.emergency.dispatch.routing.GeoPoint;

import java.time.Instant;

/** One line in the dispatcher's list. */
public record IncidentSummary(Long id, RequestStatus status, IncidentSource source, Instant createdAt,
                              GeoPoint location, VolunteerSearchState volunteer, InstructionType instruction,
                              boolean breathingAlert, boolean victimWorseAlert, boolean unacknowledgedAlert) {
}
