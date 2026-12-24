package com.emergency.dispatch.dto.incident;

import com.emergency.dispatch.entity.enums.Language;
import com.emergency.dispatch.entity.enums.RequestStatus;
import com.emergency.dispatch.routing.GeoPoint;

import java.time.Instant;
import java.util.List;

/** Everything the reporter page may show. Contains no names or phone numbers. */
public record ReporterView(RequestStatus status, GeoPoint location, Language language,
                           VolunteerSearchState volunteer, List<AnswerView> answers,
                           NoticeView notice, Instant serverTime) {
}
