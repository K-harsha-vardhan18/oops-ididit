package com.emergency.dispatch.sim;

import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.routing.GeoPoint;

/**
 * A made-up volunteer.
 *
 * @param accepts whether they accept an offer, drawn in advance so that it is the same in every scenario
 */
record SimVolunteer(GeoPoint place, Tier tier, boolean accepts) {
}
