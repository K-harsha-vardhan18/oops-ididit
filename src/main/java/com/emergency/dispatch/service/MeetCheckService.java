package com.emergency.dispatch.service;

import com.emergency.dispatch.config.DispatchConstants;
import com.emergency.dispatch.config.DispatchProperties;
import com.emergency.dispatch.dto.incident.MeetBlocker;
import com.emergency.dispatch.entity.Assignment;
import com.emergency.dispatch.entity.HelpRequest;
import com.emergency.dispatch.entity.IncidentAnswer;
import com.emergency.dispatch.entity.Volunteer;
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
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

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

    /**
     * @param driver     who would be told to drive, or null if nobody who accepted is a transporter
     * @param comparison null if the location or the ambulance base is not known
     */
    public record MeetCheck(Assignment driver, RendezvousResult comparison, List<MeetBlocker> blockers) {
    }

    public MeetCheck check(HelpRequest incident) {
        List<Assignment> offers = assignmentRepository.findByRequestIdAndStatusIn(
                incident.getId(), DispatchConstants.ACTIVE_ASSIGNMENT_STATUSES);
        Assignment driver = driver(offers).orElse(null);
        RendezvousResult comparison = compare(incident, Optional.ofNullable(driver).orElseGet(() -> mostLikely(offers)));
        return new MeetCheck(driver, comparison, blockers(incident, offers, driver, comparison));
    }

    /**
     * The volunteer who accepted as driver. Otherwise an accepted transporter who arrives after the ambulance:
     * Meet is not suggested then, but the dispatcher may still decide on it.
     */
    private static Optional<Assignment> driver(List<Assignment> offers) {
        return first(offers, offer -> isAccepted(offer) && offer.isForDriver())
                .or(() -> first(offers, offer -> isAccepted(offer) && offer.getVolunteer().getTier() == Tier.TRANSPORTER));
    }

    /** While there is no driver, the times are worked out for whoever comes closest to being one, or nobody. */
    private static Assignment mostLikely(List<Assignment> offers) {
        return first(offers, Assignment::isForDriver)
                .or(() -> first(offers, MeetCheckService::isAccepted))
                .or(() -> first(offers, offer -> true)).orElse(null);
    }

    private static Optional<Assignment> first(List<Assignment> offers, Predicate<Assignment> condition) {
        return offers.stream().filter(condition).min(Comparator.comparing(Assignment::getId));
    }

    private static boolean isAccepted(Assignment offer) {
        return offer.getStatus() == AssignmentStatus.ACCEPTED;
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

    private List<MeetBlocker> blockers(HelpRequest incident, List<Assignment> offers, Assignment driver,
                                       RendezvousResult comparison) {
        if (DispatchService.isClosed(incident)) {
            return List.of(MeetBlocker.INCIDENT_CLOSED);
        }
        List<MeetBlocker> blockers = new ArrayList<>();
        if (offers.stream().noneMatch(MeetCheckService::isAccepted)) {
            blockers.add(MeetBlocker.NO_VOLUNTEER);
        } else if (driver == null) {
            blockers.add(MeetBlocker.NOT_TRANSPORTER);
        } else {
            // An admin can change both while the volunteer is helping.
            if (!driver.getVolunteer().isVerified()) {
                blockers.add(MeetBlocker.NOT_VERIFIED);
            }
            if (driver.getVolunteer().getTier() != Tier.TRANSPORTER) {
                blockers.add(MeetBlocker.NOT_TRANSPORTER);
            }
            if (driver.getArrivedAt() == null) {
                blockers.add(MeetBlocker.VOLUNTEER_NOT_ARRIVED);
            }
        }
        IncidentAnswer trapped = answerService.current(incident.getId()).get(QuestionKey.TRAPPED);
        if (trapped != null && AnswerService.isWorse(trapped)) {
            blockers.add(MeetBlocker.TRAPPED);
        } else if (driver == null || !hasCheckedTrapped(driver)) {
            blockers.add(MeetBlocker.TRAPPED_NOT_ANSWERED);
        }
        if (comparison == null || comparison.meet() == null || comparison.meet().meetingPoint() == null) {
            blockers.add(MeetBlocker.NO_MEETING_POINT);
        }
        return blockers;
    }

    /**
     * Only the driver's own answer, given after they arrived, can allow Meet: not the reporter's, not the other
     * volunteer's, and not one from before the place changed. Until they arrive, that alone is the blocker.
     */
    private boolean hasCheckedTrapped(Assignment driver) {
        IncidentAnswer own = AnswerService.newestFrom(driver.getVolunteer(),
                answerService.all(driver.getRequest().getId())).get(QuestionKey.TRAPPED);
        return own != null
                && (driver.getArrivedAt() == null || !own.getReceivedAt().isBefore(driver.getArrivedAt()));
    }
}
