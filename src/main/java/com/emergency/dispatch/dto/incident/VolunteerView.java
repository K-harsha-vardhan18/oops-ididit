package com.emergency.dispatch.dto.incident;

import com.emergency.dispatch.entity.enums.AssignmentStatus;
import com.emergency.dispatch.entity.enums.Language;
import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.routing.GeoPoint;

import java.time.Instant;
import java.util.List;

/**
 * Everything the volunteer page may show.
 *
 * @param incidentLocation    null until the offer is accepted
 * @param drivingMinutes      estimated drive to the crash, shown with the offer
 * @param answers             the answers that count, whoever gave them
 * @param ownAnswers          this volunteer's own newest answers
 * @param routeToMeetingPoint empty unless this volunteer has been told to drive
 */
public record VolunteerView(AssignmentStatus status, Instant expiresAt, Instant serverTime,
                            Tier tier, Language language, Double drivingMinutes,
                            GeoPoint incidentLocation, Instant arrivedAt,
                            List<AnswerView> answers, List<AnswerView> ownAnswers, boolean victimWorseReported, boolean victimWorseSeen,
                            NoticeView notice, List<GeoPoint> routeToMeetingPoint) {
}
