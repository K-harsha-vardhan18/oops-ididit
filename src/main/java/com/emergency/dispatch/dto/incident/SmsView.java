package com.emergency.dispatch.dto.incident;

import com.emergency.dispatch.entity.enums.PartyRole;
import com.emergency.dispatch.entity.enums.SmsDirection;

import java.time.Instant;

/** MOCK: one simulated text message. */
public record SmsView(Long id, Long incidentId, SmsDirection direction, PartyRole party, String phoneNumber,
                      String body, String linkPath, Instant createdAt) {
}
