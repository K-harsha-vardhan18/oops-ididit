package com.emergency.dispatch.routing;

import com.emergency.dispatch.entity.enums.Tier;

import java.util.List;

/**
 * @param volunteer     where the volunteer starts, or null if nobody is available
 * @param volunteerTier null if nobody is available
 * @param ambulance     where the ambulance starts
 */
public record RendezvousInput(GeoPoint crash,
                              GeoPoint volunteer,
                              Tier volunteerTier,
                              GeoPoint ambulance,
                              List<Hospital> hospitals,
                              CareTimings timings) {
}
