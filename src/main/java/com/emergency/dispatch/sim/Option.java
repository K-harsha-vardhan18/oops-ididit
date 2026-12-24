package com.emergency.dispatch.sim;

import java.util.function.Function;

/** The rows of the result table. */
enum Option {
    WAIT("wait", "Wait", CrashResult::waitTimes),
    MEET("meet", "Meet", CrashResult::meetTimes),
    DIRECT("direct", "Direct", CrashResult::directTimes),
    AMBULANCE_ALONE("ambulance_alone", "Ambulance alone", CrashResult::ambulanceAloneTimes);

    final String key;
    final String label;
    final Function<CrashResult, Times> times;

    Option(String key, String label, Function<CrashResult, Times> times) {
        this.key = key;
        this.label = label;
        this.times = times;
    }
}
