package com.emergency.dispatch.repository;

import com.emergency.dispatch.entity.enums.Tier;

/** The few volunteer fields needed to decide who is asked first. */
public record VolunteerCandidate(Long id, double latitude, double longitude, Tier tier) {
}
