package com.emergency.dispatch.dto.incident;

import com.emergency.dispatch.entity.enums.PartyRole;

import java.time.Instant;

/**
 * @param offerId        the volunteer's offer, or null for the reporter and the ambulance
 * @param volunteerName  null for the reporter and the ambulance
 * @param acknowledgedAt null while waiting
 * @param overdue        true if still waiting after dispatch.ack-timeout
 */
public record AckView(PartyRole party, Long offerId, String volunteerName, Instant acknowledgedAt, boolean overdue) {
}
