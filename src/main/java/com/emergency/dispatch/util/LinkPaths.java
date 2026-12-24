package com.emergency.dispatch.util;

import com.emergency.dispatch.entity.Assignment;
import com.emergency.dispatch.entity.HelpRequest;

/** Paths of the pages that open with a token. They match the routes in the frontend. */
public final class LinkPaths {

    private LinkPaths() {
    }

    public static String reporter(HelpRequest incident) {
        return "/r/" + incident.getReporterToken();
    }

    public static String ambulance(HelpRequest incident) {
        return "/a/" + incident.getAmbulanceToken();
    }

    public static String volunteer(Assignment offer) {
        return "/v/" + offer.getToken();
    }
}
