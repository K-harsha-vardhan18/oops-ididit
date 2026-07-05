package com.emergency.dispatch.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HaversineUtilTest {

    @Test
    void distanceBetweenSamePointIsZero() {
        double distance = HaversineUtil.distanceInKm(12.9716, 77.5946, 12.9716, 77.5946);
        assertEquals(0.0, distance, 0.001);
    }

    @Test
    void distanceBetweenKnownPointsIsApproximate() {
        // Bengaluru to Chennai ~290 km
        double distance = HaversineUtil.distanceInKm(12.9716, 77.5946, 13.0827, 80.2707);
        assertEquals(290.0, distance, 15.0);
    }
}
