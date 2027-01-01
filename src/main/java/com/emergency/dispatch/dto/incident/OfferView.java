package com.emergency.dispatch.dto.incident;

import com.emergency.dispatch.entity.enums.AssignmentStatus;
import com.emergency.dispatch.entity.enums.Language;
import com.emergency.dispatch.entity.enums.Tier;

import java.time.Instant;

/**
 * One offer, as the dispatcher sees it. The phone number is made up.
 *
 * @param forNearest counts for the search for the nearest volunteer
 * @param forDriver  counts for the search for a driver. Can be true together with forNearest
 */
public record OfferView(Long id, Long volunteerId, String volunteerName, String phoneNumber, Tier tier,
                        Language language, AssignmentStatus status, boolean selfRequested,
                        boolean forNearest, boolean forDriver, String linkPath,
                        Instant offeredAt, Instant expiresAt, Instant acceptedAt, Instant arrivedAt) {
}
