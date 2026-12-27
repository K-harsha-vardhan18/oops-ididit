package com.emergency.dispatch.entity.enums;

/** The two searches for a volunteer that run side by side. See section 3 of docs/INTERFACES.md. */
public enum SearchType {
    /** Whoever can reach the crash first. */
    NEAREST,
    /** Someone who can reach the crash before the ambulance and drive the victim. */
    DRIVER;

    public SearchType other() {
        return this == NEAREST ? DRIVER : NEAREST;
    }
}
