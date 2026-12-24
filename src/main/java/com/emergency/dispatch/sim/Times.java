package com.emergency.dispatch.sim;

import com.emergency.dispatch.routing.CareOption;

/** Minutes after the crash was reported. */
record Times(double firstHelper, double contact, double hospital) {

    static Times of(CareOption option) {
        return new Times(option.firstHelperMinutes(), option.paramedicContactMinutes(), option.hospitalMinutes());
    }
}
