package com.emergency.dispatch.service;

import com.emergency.dispatch.dto.incident.AnswerRequest;
import com.emergency.dispatch.dto.incident.InstructionRequest;
import com.emergency.dispatch.dto.incident.RaiseIncidentRequest;
import com.emergency.dispatch.dto.incident.SeenRequest;
import com.emergency.dispatch.entity.Assignment;
import com.emergency.dispatch.entity.HelpRequest;
import com.emergency.dispatch.entity.enums.AnswerSource;
import com.emergency.dispatch.entity.enums.IncidentSource;
import com.emergency.dispatch.entity.enums.InstructionType;
import com.emergency.dispatch.entity.enums.Language;
import com.emergency.dispatch.entity.enums.NoticeKind;
import com.emergency.dispatch.entity.enums.PartyRole;
import com.emergency.dispatch.entity.enums.Speciality;
import com.emergency.dispatch.entity.enums.Urgency;
import com.emergency.dispatch.exception.BusinessException;
import com.emergency.dispatch.exception.ErrorCodes;
import com.emergency.dispatch.repository.HelpRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

/**
 * What the reporter, volunteer, ambulance and dispatcher can do on an incident, apart from finding a
 * volunteer (see {@link DispatchService}). Every method locks the incident first.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class IncidentService {

    private final HelpRequestRepository helpRequestRepository;
    private final DispatchService dispatchService;
    private final NoticeService noticeService;
    private final AnswerService answerService;
    private final MeetCheckService meetCheckService;
    private final SmsService smsService;
    private final Clock clock;

    public HelpRequest raise(RaiseIncidentRequest request, IncidentSource source) {
        HelpRequest incident = helpRequestRepository.save(HelpRequest.builder()
                .requestType(Speciality.MEDICAL)
                .urgency(Urgency.CRITICAL)
                .source(source)
                .latitude(request.location() == null ? null : request.location().latitude())
                .longitude(request.location() == null ? null : request.location().longitude())
                .reporterPhone(request.reporterPhone())
                .reporterLanguage(request.language() == null ? Language.EN : request.language())
                .createdAt(clock.instant())
                .build());
        dispatchService.open(incident);
        if (source == IncidentSource.DISPATCHER && incident.getReporterPhone() != null) {
            smsService.sendReporterLink(incident);
        }
        return incident;
    }

    /** Allowed even when the incident is closed: it changes only the reporter's own page. */
    public void changeLanguage(Long incidentId, Language language) {
        dispatchService.lockIncident(incidentId).setReporterLanguage(language);
    }

    public void answerByReporter(Long incidentId, AnswerRequest answer) {
        answerService.record(dispatchService.lockOpenIncident(incidentId), AnswerSource.REPORTER, answer);
    }

    public void answerByVolunteer(Long offerId, AnswerRequest answer) {
        Assignment offer = dispatchService.lockAcceptedOffer(offerId);
        answerService.record(offer.getRequest(), AnswerSource.VOLUNTEER, answer);
    }

    /** "Victim is worse". Tapping again raises the alert again. */
    public void reportWorse(Long offerId) {
        HelpRequest incident = dispatchService.lockAcceptedOffer(offerId).getRequest();
        incident.setVictimWorseAt(clock.instant());
        incident.setVictimWorseSeenAt(null);
    }

    /** Allowed after closing too, because a cancellation must also be acknowledged. */
    public void acknowledge(Long incidentId, PartyRole party, Long noticeId) {
        noticeService.acknowledge(dispatchService.lockIncident(incidentId), party, noticeId);
    }

    public void acknowledgeByVolunteer(Long offerId, Long noticeId) {
        Assignment offer = dispatchService.lockOfferWithNotices(offerId);
        noticeService.acknowledge(offer.getRequest(), PartyRole.VOLUNTEER, noticeId);
    }

    public void markSeen(Long incidentId, SeenRequest seen) {
        HelpRequest incident = dispatchService.lockIncident(incidentId);
        if (seen.answerIds() != null) {
            answerService.markSeen(incidentId, seen.answerIds());
        }
        // A report that came in after the console showed the last one has not been seen yet.
        boolean shownIsNewest = seen.victimWorseAt() == null
                || seen.victimWorseAt().equals(incident.getVictimWorseAt());
        if (seen.victimWorse() && shownIsNewest
                && incident.getVictimWorseAt() != null && incident.getVictimWorseSeenAt() == null) {
            incident.setVictimWorseSeenAt(clock.instant());
        }
    }

    /**
     * The dispatcher's decision. This is the only way to send Meet, and the server checks the hard rules
     * again while the incident is locked, so an answer or a cancellation cannot slip in between.
     */
    public void instruct(Long incidentId, InstructionRequest request) {
        HelpRequest incident = dispatchService.lockOpenIncident(incidentId);
        if (request.instruction() == InstructionType.STAY) {
            noticeService.publishStay(incident, NoticeKind.INSTRUCTION, "notice.stay");
            return;
        }
        if (!request.confirmed() || !request.answersConfirmedByVoice()) {
            throw new BusinessException("Confirm the instruction, and confirm the answers by voice first",
                    HttpStatus.BAD_REQUEST, ErrorCodes.CONFIRMATION_REQUIRED);
        }
        // Another dispatcher may have sent something, or the incident changed, since this one confirmed.
        if (request.noticeId() != null
                && noticeService.current(incidentId).filter(n -> n.getId().equals(request.noticeId())).isEmpty()) {
            throw new BusinessException("The instruction or the incident has changed. Check again before sending Meet.",
                    HttpStatus.CONFLICT, ErrorCodes.NOTICE_OUTDATED);
        }
        MeetCheckService.MeetCheck check = meetCheckService.check(incident);
        if (!check.blockers().isEmpty()) {
            List<String> reasons = check.blockers().stream().map(Enum::name).toList();
            throw new BusinessException("Meet is not allowed: " + String.join(", ", reasons),
                    HttpStatus.CONFLICT, ErrorCodes.MEET_BLOCKED);
        }
        noticeService.publishMeet(incident, check.comparison().meet().meetingPoint());
    }
}
