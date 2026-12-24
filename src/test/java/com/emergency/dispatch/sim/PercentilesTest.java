package com.emergency.dispatch.sim;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PercentilesTest {

    @Test
    void valuesBetweenTwoRanksAreInterpolated() {
        Percentiles result = Percentiles.of(List.of(40.0, 10.0, 30.0, 20.0));
        assertEquals(25, result.median(), 1e-9);  // position 1.5
        assertEquals(37, result.p90(), 1e-9);     // position 2.7
    }

    @Test
    void oddNumberOfValuesHasTheMiddleOneAsMedian() {
        Percentiles result = Percentiles.of(List.of(0.0, 1.0, 2.0, 3.0, 4.0, 5.0, 6.0, 7.0, 8.0, 9.0, 100.0));
        assertEquals(5, result.median(), 1e-9);
        assertEquals(9, result.p90(), 1e-9);
    }

    @Test
    void oneValueOrNone() {
        assertEquals(new Percentiles(7, 7), Percentiles.of(List.of(7.0)));
        assertTrue(Double.isNaN(Percentiles.of(List.of()).median()));
    }
}
