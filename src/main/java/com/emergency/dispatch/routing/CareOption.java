package com.emergency.dispatch.routing;

import java.util.List;

/**
 * Times for one way of getting care. All are minutes after the crash was reported.
 *
 * @param firstHelperMinutes      volunteer or ambulance at the crash, whichever is first
 * @param paramedicContactMinutes victim and ambulance crew in the same place. For Direct there is
 *                                no ambulance, so this equals hospitalMinutes
 * @param meetingPoint            set for Meet only
 * @param volunteerRoute          crash to meeting point (Meet) or to hospital (Direct); empty for Wait
 * @param ambulanceRoute          base to crash (Wait) or to meeting point (Meet); empty for Direct
 */
public record CareOption(double firstHelperMinutes,
                         double paramedicContactMinutes,
                         double hospitalMinutes,
                         Hospital hospital,
                         MeetingPoint meetingPoint,
                         List<GeoPoint> volunteerRoute,
                         List<GeoPoint> ambulanceRoute) {
}
