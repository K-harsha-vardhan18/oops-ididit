package com.emergency.dispatch.service;

import com.emergency.dispatch.config.DispatchConstants;
import com.emergency.dispatch.dto.incident.AmbulanceView;
import com.emergency.dispatch.dto.incident.AnswerView;
import com.emergency.dispatch.dto.incident.DispatcherNoticeView;
import com.emergency.dispatch.dto.incident.IncidentDetail;
import com.emergency.dispatch.dto.incident.IncidentSummary;
import com.emergency.dispatch.dto.incident.NoticeView;
import com.emergency.dispatch.dto.incident.OfferView;
import com.emergency.dispatch.dto.incident.OptionsView;
import com.emergency.dispatch.dto.incident.ReporterView;
import com.emergency.dispatch.dto.incident.SmsView;
import com.emergency.dispatch.dto.incident.VolunteerSearchState;
import com.emergency.dispatch.dto.incident.VolunteerView;
import com.emergency.dispatch.entity.Assignment;
import com.emergency.dispatch.entity.HelpRequest;
import com.emergency.dispatch.entity.IncidentAnswer;
import com.emergency.dispatch.entity.Volunteer;
import com.emergency.dispatch.entity.enums.AssignmentStatus;
import com.emergency.dispatch.entity.enums.InstructionType;
import com.emergency.dispatch.entity.enums.PartyRole;
import com.emergency.dispatch.entity.enums.QuestionKey;
import com.emergency.dispatch.entity.enums.RequestStatus;
import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.exception.BusinessException;
import com.emergency.dispatch.exception.ErrorCodes;
import com.emergency.dispatch.exception.ResourceNotFoundException;
import com.emergency.dispatch.repository.AssignmentRepository;
import com.emergency.dispatch.repository.HelpRequestRepository;
import com.emergency.dispatch.repository.MockSmsRepository;
import com.emergency.dispatch.routing.AmbulanceBase;
import com.emergency.dispatch.routing.GeoPoint;
import com.emergency.dispatch.routing.NotSuggestedReason;
import com.emergency.dispatch.routing.RendezvousResult;
import com.emergency.dispatch.routing.Route;
import com.emergency.dispatch.routing.TravelTimeService;
import com.emergency.dispatch.routing.VehicleType;
import com.emergency.dispatch.util.LinkPaths;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/** Builds what each page may show. Anything a party must not see is left out here. Changes nothing. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class IncidentViewService {

    private final HelpRequestRepository helpRequestRepository;
    private final AssignmentRepository assignmentRepository;
    private final MockSmsRepository smsRepository;
    private final DispatchService dispatchService;
    private final NoticeService noticeService;
    private final AnswerService answerService;
    private final MeetCheckService meetCheckService;
    private final TravelTimeService travelTimeService;
    private final Clock clock;

    // ---- Pages opened with a link ----

    /** The reporter sees their own answers only, so "Dispatcher received" is about what they sent. */
    public ReporterView reporter(Long incidentId) {
        HelpRequest incident = getIncident(incidentId);
        List<AnswerView> ownAnswers = toViews(
                AnswerService.newestFromReporter(answerService.all(incidentId)).values());
        return new ReporterView(incident.getStatus(), DispatchService.locationOf(incident).orElse(null),
                incident.getReporterLanguage(), searchState(incident), ownAnswers,
                noticeService.currentView(incidentId, PartyRole.REPORTER), clock.instant());
    }

    public VolunteerView volunteer(Long offerId) {
        Assignment offer = assignmentRepository.findById(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment", offerId));
        return switch (offer.getStatus()) {
            case ASSIGNED -> waitingOffer(offer);
            case ACCEPTED -> acceptedOffer(offer);
            case REJECTED, EXPIRED, CANCELLED, COMPLETED -> closedOffer(offer);
        };
    }

    /** Before accepting: how far it is, but not where, and nothing about the victim. */
    private VolunteerView waitingOffer(Assignment offer) {
        return new VolunteerView(offer.getStatus(), offer.getExpiresAt(), clock.instant(),
                offer.getVolunteer().getTier(), offer.getVolunteer().getLanguage(), drivingMinutes(offer),
                null, null, List.of(), List.of(), false, false, null, List.of());
    }

    private VolunteerView acceptedOffer(Assignment offer) {
        HelpRequest incident = offer.getRequest();
        NoticeView notice = noticeService.currentView(offer);
        List<AnswerView> answers = toViews(currentAnswers(incident));
        List<AnswerView> ownAnswers = toViews(
                AnswerService.newestFrom(offer.getVolunteer(), answerService.all(incident.getId())).values());
        return new VolunteerView(offer.getStatus(), offer.getExpiresAt(), clock.instant(),
                offer.getVolunteer().getTier(), offer.getVolunteer().getLanguage(), drivingMinutes(offer),
                DispatchService.locationOf(incident).orElse(null), offer.getArrivedAt(), answers, ownAnswers,
                incident.getVictimWorseAt() != null, incident.getVictimWorseSeenAt() != null,
                notice, routeToMeetingPoint(incident, notice));
    }

    /**
     * Only the status. Tier and language are the volunteer's own and let the page pick its text. If the
     * incident was cancelled while they were helping, also that notice, because they must acknowledge it.
     */
    private VolunteerView closedOffer(Assignment offer) {
        NoticeView notice = offer.getsNotices() ? noticeService.currentView(offer) : null;
        return new VolunteerView(offer.getStatus(), null, clock.instant(),
                offer.getVolunteer().getTier(), offer.getVolunteer().getLanguage(), null,
                null, null, List.of(), List.of(), false, false, notice, List.of());
    }

    public AmbulanceView ambulance(Long incidentId) {
        HelpRequest incident = getIncident(incidentId);
        AmbulanceBase base = dispatchService.ambulanceBase(incident).orElse(null);
        GeoPoint crash = DispatchService.locationOf(incident).orElse(null);
        NoticeView notice = noticeService.currentView(incidentId, PartyRole.AMBULANCE);
        GeoPoint destination = isMeet(notice) ? notice.meetingPoint().location() : crash;
        List<GeoPoint> route = base == null || destination == null ? List.of()
                : travelTimeService.route(base.location(), destination, VehicleType.AMBULANCE)
                        .map(Route::points).orElse(List.of());
        return new AmbulanceView(incident.getStatus(), base, crash, destination, route, notice, clock.instant());
    }

    // ---- Dispatcher console ----

    public List<IncidentSummary> summaries() {
        return helpRequestRepository.findAllByOrderByIdDesc().stream()
                .map(incident -> summary(incident, noticeService.dispatcherViews(incident)))
                .toList();
    }

    public IncidentDetail detail(Long incidentId) {
        HelpRequest incident = getIncident(incidentId);
        List<DispatcherNoticeView> notices = noticeService.dispatcherViews(incident);
        List<OfferView> offers = assignmentRepository.findByRequestIdOrderByIdDesc(incidentId).stream()
                .map(IncidentViewService::toOfferView)
                .toList();
        MeetCheckService.MeetCheck check = meetCheckService.check(incident);
        return new IncidentDetail(summary(incident, notices), incident.getReporterPhone(),
                incident.getReporterLanguage(), LinkPaths.reporter(incident), LinkPaths.ambulance(incident),
                dispatchService.ambulanceBase(incident).orElse(null),
                toViews(answerService.all(incidentId)), toViews(currentAnswers(incident)),
                offers, activeOffer(offers, OfferView::forNearest), activeOffer(offers, OfferView::forDriver),
                check.driver() == null ? null : toOfferView(check.driver()), notices, check.blockers(),
                true, incident.getVictimWorseAt(), incident.getCancelReason(), clock.instant());
    }

    public OptionsView options(Long incidentId) {
        HelpRequest incident = getIncident(incidentId);
        if (DispatchService.locationOf(incident).isEmpty()) {
            throw new BusinessException("The location is not known yet", HttpStatus.CONFLICT, ErrorCodes.NO_LOCATION);
        }
        MeetCheckService.MeetCheck check = meetCheckService.check(incident);
        RendezvousResult comparison = check.comparison() != null ? check.comparison()
                : new RendezvousResult(null, null, null, false, List.of(NotSuggestedReason.NO_ROUTE));
        return new OptionsView(comparison, check.blockers());
    }

    public List<SmsView> smsOutbox() {
        return smsRepository.findAllByOrderByIdDesc().stream()
                .map(sms -> new SmsView(sms.getId(), sms.getRequest() == null ? null : sms.getRequest().getId(),
                        sms.getDirection(), sms.getParty(), sms.getPhoneNumber(), sms.getBody(), sms.getLinkPath(),
                        sms.getCreatedAt()))
                .toList();
    }

    // ---- Parts ----

    private IncidentSummary summary(HelpRequest incident, List<DispatcherNoticeView> notices) {
        DispatcherNoticeView current = notices.isEmpty() ? null : notices.getFirst();
        InstructionType instruction = current == null ? InstructionType.STAY : current.instruction();
        IncidentAnswer breathing = answerService.current(incident.getId()).get(QuestionKey.BREATHING);
        boolean open = !DispatchService.isClosed(incident);
        return new IncidentSummary(incident.getId(), incident.getStatus(), incident.getSource(),
                incident.getCreatedAt(), DispatchService.locationOf(incident).orElse(null), searchState(incident),
                instruction,
                breathing != null && AnswerService.isWorse(breathing),
                incident.getVictimWorseAt() != null && incident.getVictimWorseSeenAt() == null,
                current != null && current.acks().stream().anyMatch(ack -> ack.overdue()),
                open && instruction == InstructionType.MEET && !meetCheckService.check(incident).blockers().isEmpty(),
                open && answerService.reporterSaysWorse(incident.getId()),
                open && incident.getNoVolunteerSince() != null, open && noDriverFound(incident));
    }

    private boolean noDriverFound(HelpRequest incident) {
        List<Assignment> active = assignmentRepository.findByRequestIdAndStatusIn(
                incident.getId(), DispatchConstants.ACTIVE_ASSIGNMENT_STATUSES);
        return incident.getStatus() == RequestStatus.ASSIGNED && DispatchService.locationOf(incident).isPresent()
                && active.stream().noneMatch(offer -> offer.isForDriver()
                || offer.getStatus() == AssignmentStatus.ACCEPTED && offer.getVolunteer().getTier() == Tier.TRANSPORTER);
    }

    private static OfferView activeOffer(List<OfferView> offers, Predicate<OfferView> search) {
        return offers.stream()
                .filter(offer -> DispatchConstants.ACTIVE_ASSIGNMENT_STATUSES.contains(offer.status()))
                .filter(search)
                .findFirst().orElse(null);
    }

    /** With two volunteers, the reporter is told about the one who is, or will be, there first. */
    private VolunteerSearchState searchState(HelpRequest incident) {
        List<Assignment> helpers = assignmentRepository.findByRequestIdAndStatusIn(
                incident.getId(), Set.of(AssignmentStatus.ACCEPTED, AssignmentStatus.COMPLETED));
        if (!helpers.isEmpty()) {
            return helpers.stream().allMatch(offer -> offer.getArrivedAt() == null)
                    ? VolunteerSearchState.ON_THE_WAY : VolunteerSearchState.ARRIVED;
        }
        if (DispatchService.isClosed(incident) || incident.getStatus() == RequestStatus.UNASSIGNED) {
            return VolunteerSearchState.NONE_FOUND;
        }
        return DispatchService.locationOf(incident).isEmpty()
                ? VolunteerSearchState.WAITING_FOR_LOCATION : VolunteerSearchState.SEARCHING;
    }

    private Collection<IncidentAnswer> currentAnswers(HelpRequest incident) {
        return answerService.current(incident.getId()).values();
    }

    private static List<AnswerView> toViews(Collection<IncidentAnswer> answers) {
        return answers.stream().map(AnswerService::toView).toList();
    }

    private static OfferView toOfferView(Assignment offer) {
        Volunteer volunteer = offer.getVolunteer();
        return new OfferView(offer.getId(), volunteer.getId(), volunteer.getName(), volunteer.getPhoneNumber(),
                volunteer.getTier(), volunteer.getLanguage(), offer.getStatus(), offer.isSelfRequested(),
                offer.isForNearest(), offer.isForDriver(), LinkPaths.volunteer(offer), offer.getAssignedAt(), offer.getExpiresAt(), offer.getAcceptedAt(),
                offer.getArrivedAt());
    }

    /** Null if a position or a road is missing. */
    private Double drivingMinutes(Assignment offer) {
        Volunteer volunteer = offer.getVolunteer();
        Optional<GeoPoint> crash = DispatchService.locationOf(offer.getRequest());
        if (crash.isEmpty() || volunteer.getLatitude() == null || volunteer.getLongitude() == null) {
            return null;
        }
        return travelTimeService.route(new GeoPoint(volunteer.getLatitude(), volunteer.getLongitude()),
                crash.get(), VehicleType.VOLUNTEER).map(Route::minutes).orElse(null);
    }

    private List<GeoPoint> routeToMeetingPoint(HelpRequest incident, NoticeView notice) {
        Optional<GeoPoint> crash = DispatchService.locationOf(incident);
        if (!isMeet(notice) || crash.isEmpty()) {
            return List.of();
        }
        return travelTimeService.route(crash.get(), notice.meetingPoint().location(), VehicleType.VOLUNTEER)
                .map(Route::points).orElse(List.of());
    }

    private static boolean isMeet(NoticeView notice) {
        return notice != null && notice.instruction() == InstructionType.MEET && notice.meetingPoint() != null;
    }

    private HelpRequest getIncident(Long incidentId) {
        return helpRequestRepository.findById(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Request", incidentId));
    }
}
