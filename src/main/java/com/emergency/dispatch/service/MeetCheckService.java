package com.emergency.dispatch.service;

import com.emergency.dispatch.config.DispatchConstants;
import com.emergency.dispatch.config.DispatchProperties;
import com.emergency.dispatch.dto.incident.MeetBlocker;
import com.emergency.dispatch.entity.Assignment;
import com.emergency.dispatch.entity.HelpRequest;
import com.emergency.dispatch.entity.IncidentAnswer;
import com.emergency.dispatch.entity.Volunteer;
import com.emergency.dispatch.entity.enums.AnswerSource;
import com.emergency.dispatch.entity.enums.AssignmentStatus;
import com.emergency.dispatch.entity.enums.QuestionKey;
import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.repository.AssignmentRepository;
import com.emergency.dispatch.routing.AmbulanceBase;
import com.emergency.dispatch.routing.GeoPoint;
import com.emergency.dispatch.routing.MapDataService;
import com.emergency.dispatch.routing.RendezvousInput;
import com.emergency.dispatch.routing.RendezvousResult;
import com.emergency.dispatch.routing.RendezvousService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Compares Wait, Meet and Direct for an incident, and applies the hard rules that disable Meet. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeetCheckService {

    private final AssignmentRepository assignmentRepository;
    private final AnswerService answerService;
    private final DispatchService dispatchService;
    private final MapDataService mapDataService;
    private final RendezvousService rendezvousService;
    private final DispatchProperties properties;

    /** @param comparison null if the location or the ambulance base is not known */
    public record MeetCheck(RendezvousResult comparison, List<MeetBlocker> blockers) {
    }

    public MeetCheck check(HelpRequest incident) {
        // The accepted volunteer, or else the one being asked. There is at most one of either.
        Assignment offer = assignmentRepository.findFirstByRequestIdAndStatusIn(
                incident.getId(), DispatchConstants.ACTIVE_ASSIGNMENT_STATUSES).orElse(null);
        RendezvousResult comparison = compare(incident, offer);
        return new MeetCheck(comparison, blockers(incident, offer, comparison));
    }

    private RendezvousResult compare(HelpRequest incident, Assignment offer) {
        Optional<GeoPoint> crash = DispatchService.locationOf(incident);
        Optional<AmbulanceBase> base = dispatchService.ambulanceBase(incident);
        if (crash.isEmpty() || base.isEmpty()) {
            return null;
        }
        GeoPoint start = null;
        Tier tier = null;
        if (offer != null && offer.getVolunteer().getLatitude() != null
                && offer.getVolunteer().getLongitude() != null) {
            Volunteer volunteer = offer.getVolunteer();
            start = new GeoPoint(volunteer.getLatitude(), volunteer.getLongitude());
            tier = volunteer.getTier();
        }
        return rendezvousService.compare(new RendezvousInput(crash.get(), start, tier, base.get().location(),
                mapDataService.roadMap().hospitals(), properties.timings()));
    }

    private List<MeetBlocker> blockers(HelpRequest incident, Assignment offer, RendezvousResult comparison) {
        if (DispatchService.isClosed(incident)) {
            return List.of(MeetBlocker.INCIDENT_CLOSED);
        }
        List<MeetBlocker> blockers = new ArrayList<>();
        if (offer == null || offer.getStatus() != AssignmentStatus.ACCEPTED) {
            blockers.add(MeetBlocker.NO_VOLUNTEER);
        } else {
            // An admin can change both while the volunteer is helping.
            if (!offer.getVolunteer().isVerified()) {
                blockers.add(MeetBlocker.NOT_VERIFIED);
            }
            if (offer.getVolunteer().getTier() != Tier.TRANSPORTER) {
                blockers.add(MeetBlocker.NOT_TRANSPORTER);
            }
            if (offer.getArrivedAt() == null) {
                blockers.add(MeetBlocker.VOLUNTEER_NOT_ARRIVED);
            }
        }
        IncidentAnswer trapped = AnswerService.current(answerService.all(incident.getId())).get(QuestionKey.TRAPPED);
        if (trapped != null && AnswerService.isWorse(trapped)) {
            blockers.add(MeetBlocker.TRAPPED);
        } else if (trapped == null || isFromBeforeArrival(trapped, offer)) {
            blockers.add(MeetBlocker.TRAPPED_NOT_ANSWERED);
        }
        if (comparison == null || comparison.meet() == null || comparison.meet().meetingPoint() == null) {
            blockers.add(MeetBlocker.NO_MEETING_POINT);
        }
        return blockers;
    }

    /** An earlier volunteer's "No", or one given before the place changed, cannot allow Meet. */
    private static boolean isFromBeforeArrival(IncidentAnswer answer, Assignment offer) {
        return answer.getSource() == AnswerSource.VOLUNTEER
                && offer != null && offer.getArrivedAt() != null
                && answer.getReceivedAt().isBefore(offer.getArrivedAt());
    }
}
