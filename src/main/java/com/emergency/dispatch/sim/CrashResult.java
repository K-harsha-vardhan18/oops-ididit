package com.emergency.dispatch.sim;

import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.routing.MeetingPoint;
import com.emergency.dispatch.routing.NotSuggestedReason;

import java.util.List;

/**
 * One crash in one scenario.
 *
 * @param leftOut          why the crash could not be counted, or null if it was. If set, most other fields are null
 * @param unanswered       offers that ran out before somebody accepted
 * @param tier             of the volunteer whose times Meet and Direct use, or null if nobody accepted. With two
 *                         volunteers, this is the driver
 * @param volunteerArrival when that volunteer is at the crash; null if nobody accepted
 * @param otherTier        of the second volunteer, who stays with the victim; null if there is none
 * @param otherArrival     when the second volunteer is at the crash; null if there is none
 * @param meetTimes        Meet if the rule suggests it, else the same as Wait
 * @param directTimes      Direct if a transporter accepted, else the same as Wait
 * @param reasons          every suggestion rule that failed
 * @param meetingPoint     set only if Meet is suggested
 * @param meetingCheck     set only if Meet is suggested
 */
record CrashResult(Crash crash, String leftOut, String base, int unanswered, Tier tier, Double volunteerArrival,
                   Tier otherTier, Double otherArrival, Double ambulanceArrival, Group group, List<NotSuggestedReason> reasons,
                   Times waitTimes, Times meetTimes, Times directTimes, Times ambulanceAloneTimes,
                   MeetingPoint meetingPoint, MeetingCheck meetingCheck) {

    static CrashResult leftOut(Crash crash, String reason) {
        return new CrashResult(crash, reason, null, 0, null, null, null, null, null, null, List.of(),
                null, null, null, null, null, null);
    }

    boolean suggested() {
        return group == Group.MEET_SUGGESTED;
    }

    boolean twoVolunteers() {
        return otherTier != null;
    }

    boolean bothBeforeAmbulance() {
        return twoVolunteers() && isBefore(volunteerArrival) && isBefore(otherArrival);
    }

    private boolean isBefore(Double arrival) {
        return arrival != null && arrival < ambulanceArrival;
    }

    double contactSaved() {
        return waitTimes.contact() - meetTimes.contact();
    }

    double hospitalSaved() {
        return waitTimes.hospital() - meetTimes.hospital();
    }
}
