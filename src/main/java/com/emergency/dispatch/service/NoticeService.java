package com.emergency.dispatch.service;

import com.emergency.dispatch.config.DispatchProperties;
import com.emergency.dispatch.dto.incident.AckView;
import com.emergency.dispatch.dto.incident.DispatcherNoticeView;
import com.emergency.dispatch.dto.incident.NoticeView;
import com.emergency.dispatch.entity.Assignment;
import com.emergency.dispatch.entity.HelpRequest;
import com.emergency.dispatch.entity.IncidentNotice;
import com.emergency.dispatch.entity.NoticeAck;
import com.emergency.dispatch.entity.enums.AssignmentStatus;
import com.emergency.dispatch.entity.enums.InstructionType;
import com.emergency.dispatch.entity.enums.NoticeKind;
import com.emergency.dispatch.entity.enums.PartyRole;
import com.emergency.dispatch.entity.enums.RequestStatus;
import com.emergency.dispatch.exception.BusinessException;
import com.emergency.dispatch.exception.ErrorCodes;
import com.emergency.dispatch.repository.AssignmentRepository;
import com.emergency.dispatch.repository.IncidentNoticeRepository;
import com.emergency.dispatch.repository.NoticeAckRepository;
import com.emergency.dispatch.routing.GeoPoint;
import com.emergency.dispatch.routing.MeetingPoint;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Notices everyone on an incident must acknowledge. The rules are in section 5 of docs/INTERFACES.md. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NoticeService {

    private final IncidentNoticeRepository noticeRepository;
    private final NoticeAckRepository ackRepository;
    private final AssignmentRepository assignmentRepository;
    private final SmsService smsService;
    private final DispatchProperties properties;
    private final Clock clock;

    /** Any notice except Meet: the instruction is always to stay. */
    @Transactional
    public void publishStay(HelpRequest incident, NoticeKind kind, String messageKey) {
        publish(incident, kind, InstructionType.STAY, messageKey, null);
    }

    /** Only the dispatcher's own action may lead here. */
    @Transactional
    public void publishMeet(HelpRequest incident, MeetingPoint meetingPoint) {
        publish(incident, NoticeKind.INSTRUCTION, InstructionType.MEET, "notice.meet", meetingPoint);
    }

    private void publish(HelpRequest incident, NoticeKind kind, InstructionType instruction, String messageKey,
                         MeetingPoint meetingPoint) {
        IncidentNotice.IncidentNoticeBuilder notice = IncidentNotice.builder()
                .request(incident)
                .kind(kind)
                .instruction(instruction)
                .messageKey(messageKey)
                .createdAt(clock.instant());
        if (meetingPoint != null) {
            notice.meetingNodeId(meetingPoint.nodeId())
                    .meetingLatitude(meetingPoint.location().latitude())
                    .meetingLongitude(meetingPoint.location().longitude())
                    .meetingLabel(meetingPoint.label());
        }
        noticeRepository.save(notice.build());

        // The volunteer's page may be closed, so also "send" a message.
        acceptedOffer(incident.getId()).ifPresent(smsService::sendChanged);
    }

    /** The caller must hold the incident lock. Tapping twice is harmless. */
    @Transactional
    public void acknowledge(HelpRequest incident, PartyRole party, Long noticeId) {
        IncidentNotice current = current(incident.getId())
                .filter(notice -> notice.getId().equals(noticeId))
                .orElseThrow(() -> new BusinessException("There is a newer notice. Read it first.",
                        HttpStatus.CONFLICT, ErrorCodes.NOTICE_OUTDATED));
        if (!ackRepository.existsByNoticeIdAndParty(current.getId(), party)) {
            ackRepository.save(NoticeAck.builder()
                    .notice(current)
                    .party(party)
                    .acknowledgedAt(clock.instant())
                    .build());
        }
    }

    public Optional<IncidentNotice> current(Long incidentId) {
        return noticeRepository.findFirstByRequestIdOrderByIdDesc(incidentId);
    }

    /** The current notice as one party sees it, or null. */
    public NoticeView currentView(Long incidentId, PartyRole party) {
        return current(incidentId)
                .map(notice -> new NoticeView(notice.getId(), notice.getKind(), notice.getInstruction(),
                        notice.getMessageKey(), meetingPoint(notice), notice.getCreatedAt(),
                        ackRepository.existsByNoticeIdAndParty(notice.getId(), party)))
                .orElse(null);
    }

    /** Every notice, newest first, with who has acknowledged it. */
    public List<DispatcherNoticeView> dispatcherViews(HelpRequest incident) {
        Assignment accepted = assignmentRepository.findByRequestId(incident.getId()).stream()
                .filter(Assignment::getsNotices)
                .findFirst().orElse(null);
        List<IncidentNotice> notices = noticeRepository.findByRequestIdOrderByIdDesc(incident.getId());
        List<DispatcherNoticeView> views = new ArrayList<>();
        for (int i = 0; i < notices.size(); i++) {
            IncidentNotice notice = notices.get(i);
            boolean isCurrent = i == 0;
            boolean isFirst = i == notices.size() - 1;
            views.add(new DispatcherNoticeView(notice.getId(), notice.getKind(), notice.getInstruction(),
                    notice.getMessageKey(), meetingPoint(notice), notice.getCreatedAt(),
                    ackViews(notice, isCurrent, isFirst, accepted)));
        }
        return views;
    }

    private List<AckView> ackViews(IncidentNotice notice, boolean isCurrent, boolean isFirst, Assignment accepted) {
        Map<PartyRole, Instant> acknowledged = new EnumMap<>(PartyRole.class);
        ackRepository.findByNoticeId(notice.getId())
                .forEach(ack -> acknowledged.put(ack.getParty(), ack.getAcknowledgedAt()));

        // Old notices no longer need an answer, and neither does anything on a finished incident.
        boolean mayBeOverdue = isCurrent && notice.getRequest().getStatus() != RequestStatus.COMPLETED;

        List<AckView> views = new ArrayList<>();
        for (PartyRole party : PartyRole.values()) {
            Instant acknowledgedAt = acknowledged.get(party);
            boolean overdue = false;
            if (party == PartyRole.VOLUNTEER) {
                boolean onIncident = isCurrent && accepted != null;
                if (!onIncident && acknowledgedAt == null) {
                    continue;
                }
                overdue = onIncident && isLate(later(notice.getCreatedAt(), accepted.getAcceptedAt()));
            } else if (!isFirst) {
                // Nobody may have opened these links yet when the first notice appears, so that one is never late.
                overdue = isLate(notice.getCreatedAt());
            }
            views.add(new AckView(party, acknowledgedAt, mayBeOverdue && acknowledgedAt == null && overdue));
        }
        return views;
    }

    private boolean isLate(Instant start) {
        return clock.instant().isAfter(start.plus(properties.ackTimeout()));
    }

    private static Instant later(Instant a, Instant b) {
        return b != null && b.isAfter(a) ? b : a;
    }

    private Optional<Assignment> acceptedOffer(Long incidentId) {
        return assignmentRepository.findFirstByRequestIdAndStatusIn(incidentId, Set.of(AssignmentStatus.ACCEPTED));
    }

    private static MeetingPoint meetingPoint(IncidentNotice notice) {
        if (notice.getMeetingLatitude() == null) {
            return null;
        }
        return new MeetingPoint(notice.getMeetingNodeId(),
                new GeoPoint(notice.getMeetingLatitude(), notice.getMeetingLongitude()), notice.getMeetingLabel());
    }
}
