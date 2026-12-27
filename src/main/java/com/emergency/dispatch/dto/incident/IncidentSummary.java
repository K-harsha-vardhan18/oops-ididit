package com.emergency.dispatch.dto.incident;

import com.emergency.dispatch.entity.enums.IncidentSource;
import com.emergency.dispatch.entity.enums.InstructionType;
import com.emergency.dispatch.entity.enums.RequestStatus;
import com.emergency.dispatch.routing.GeoPoint;

import java.time.Instant;

/**
 * One line in the dispatcher's list.
 *
 * @param meetProblemAlert    Meet is the current instruction, but a rule no longer allows it
 * @param reporterWorseAlert  the volunteer's answer counts, but the reporter has since given a worse one
 * @param noVolunteerAlert    everyone has been asked at least once and nobody has accepted
 * @param noDriverFound       someone has accepted, but nobody who can drive, and no driver is being asked
 */
public record IncidentSummary(Long id, RequestStatus status, IncidentSource source, Instant createdAt,
                              GeoPoint location, VolunteerSearchState volunteer, InstructionType instruction,
                              boolean breathingAlert, boolean victimWorseAlert, boolean unacknowledgedAlert,
                              boolean meetProblemAlert, boolean reporterWorseAlert,
                              boolean noVolunteerAlert, boolean noDriverFound) {
}
