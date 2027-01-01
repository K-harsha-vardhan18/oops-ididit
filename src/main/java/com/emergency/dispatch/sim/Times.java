package com.emergency.dispatch.sim;

import com.emergency.dispatch.routing.CareOption;

/** Minutes after the crash was reported. */
record Times(double firstHelper, double contact, double hospital) {

    static Times of(CareOption option) {
        return new Times(option.firstHelperMinutes(), option.paramedicContactMinutes(), option.hospitalMinutes());
    }

    /** @param other when the second volunteer arrives, or null if there is none */
    Times withHelperAt(Double other) {
        return other == null ? this : new Times(Math.min(firstHelper, other), contact, hospital);
    }
}
