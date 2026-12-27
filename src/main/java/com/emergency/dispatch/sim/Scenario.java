package com.emergency.dispatch.sim;

/**
 * @param volunteers number of volunteers in the area
 * @param extraDelay minutes added to the normal dispatch delay
 * @param order      how the volunteers are asked
 */
record Scenario(int volunteers, int extraDelay, AskingOrder order) {
}
