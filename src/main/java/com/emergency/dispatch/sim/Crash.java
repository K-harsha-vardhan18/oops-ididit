package com.emergency.dispatch.sim;

import com.emergency.dispatch.routing.GeoPoint;

import java.util.List;

/**
 * A made-up crash on a mapped road, with the volunteers who are in the area at that moment.
 *
 * @param number     counts from 1
 * @param roadRef    road number such as NH55, or null
 * @param volunteers enough for the highest density. A lower density uses the first ones in the list
 */
record Crash(int number, GeoPoint place, String roadClass, String roadRef, List<SimVolunteer> volunteers) {
}
