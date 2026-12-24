package com.emergency.dispatch.dto.incident;

import com.emergency.dispatch.entity.enums.AssignmentStatus;
import com.emergency.dispatch.entity.enums.Language;
import com.emergency.dispatch.entity.enums.Tier;

import java.time.Instant;

/** One offer, as the dispatcher sees it. The phone number is made up. */
public record OfferView(Long id, Long volunteerId, String volunteerName, String phoneNumber, Tier tier,
                        Language language, AssignmentStatus status, boolean selfRequested, String linkPath,
                        Instant offeredAt, Instant expiresAt, Instant acceptedAt, Instant arrivedAt) {
}
