package com.emergency.dispatch.dto.incident;

import com.emergency.dispatch.entity.enums.RequestStatus;
import com.emergency.dispatch.routing.AmbulanceBase;
import com.emergency.dispatch.routing.GeoPoint;

import java.time.Instant;
import java.util.List;

/** Everything the ambulance page may show. The destination is the crash, or the meeting point for MEET. */
public record AmbulanceView(RequestStatus status, AmbulanceBase base, GeoPoint incidentLocation,
                            GeoPoint destination, List<GeoPoint> route, NoticeView notice, Instant serverTime) {
}
