package com.emergency.dispatch.sim;

/** How volunteers are asked. Both orders run on the same crashes, volunteers and random draws. */
enum AskingOrder {
    /** As the app asked before 28 December 2026. Kept to compare with. */
    ONE_AT_A_TIME("one-at-a-time/"),
    /** As the app asks now: the nearest volunteer and a driver, side by side. */
    TWO_SEARCHES("");

    /** Where the files go, inside results/. */
    final String folder;

    AskingOrder(String folder) {
        this.folder = folder;
    }
}
