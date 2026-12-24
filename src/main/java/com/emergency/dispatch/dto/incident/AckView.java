package com.emergency.dispatch.dto.incident;

import com.emergency.dispatch.entity.enums.PartyRole;

import java.time.Instant;

/**
 * @param acknowledgedAt null while waiting
 * @param overdue        true if still waiting after dispatch.ack-timeout
 */
public record AckView(PartyRole party, Instant acknowledgedAt, boolean overdue) {
}
