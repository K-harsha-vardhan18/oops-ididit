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
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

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

        // The volunteers' pages may be closed, so also "send" a message.
        assignmentRepository.findByRequestIdAndStatusIn(incident.getId(), Set.of(AssignmentStatus.ACCEPTED))
                .forEach(smsService::sendChanged);
    }

    /**
     * The caller must hold the incident lock. Tapping twice is harmless.
     *
     * @param offer the volunteer's offer, or null for the reporter and the ambulance
     */
    @Transactional
    public void acknowledge(HelpRequest incident, PartyRole party, Assignment offer, Long noticeId) {
        IncidentNotice current = current(incident.getId())
                .filter(notice -> notice.getId().equals(noticeId))
                .orElseThrow(() -> new BusinessException("There is a newer notice. Read it first.",
                        HttpStatus.CONFLICT, ErrorCodes.NOTICE_OUTDATED));
        if (!hasAcknowledged(current, party, offer)) {
            ackRepository.save(NoticeAck.builder()
                    .notice(current)
                    .party(party)
                    .offerId(ackKey(offer))
                    .acknowledgedAt(clock.instant())
                    .build());
        }
    }

    public Optional<IncidentNotice> current(Long incidentId) {
        return noticeRepository.findFirstByRequestIdOrderByIdDesc(incidentId);
    }

    public boolean isMeet(Long incidentId) {
        return current(incidentId).filter(notice -> notice.getInstruction() == InstructionType.MEET).isPresent();
    }

    /** The current notice as the reporter or the ambulance sees it, or null. */
    public NoticeView currentView(Long incidentId, PartyRole party) {
        return current(incidentId).map(notice -> toView(notice, notice.getMessageKey(), meetingPoint(notice),
                hasAcknowledged(notice, party, null))).orElse(null);
    }

    /** The current notice as one volunteer sees it, or null. Only the driver is told to drive, and where to. */
    public NoticeView currentView(Assignment offer) {
        return current(offer.getRequest().getId()).map(notice -> {
            boolean otherIsDriving = notice.getInstruction() == InstructionType.MEET && !offer.isForDriver();
            return toView(notice, otherIsDriving ? "notice.meet.other" : notice.getMessageKey(),
                    otherIsDriving ? null : meetingPoint(notice),
                    hasAcknowledged(notice, PartyRole.VOLUNTEER, offer));
        }).orElse(null);
    }

    private static NoticeView toView(IncidentNotice notice, String messageKey, MeetingPoint meetingPoint,
                                     boolean acknowledged) {
        return new NoticeView(notice.getId(), notice.getKind(), notice.getInstruction(), messageKey, meetingPoint,
                notice.getCreatedAt(), acknowledged);
    }

    private boolean hasAcknowledged(IncidentNotice notice, PartyRole party, Assignment offer) {
        return ackRepository.existsByNoticeIdAndPartyAndOfferId(notice.getId(), party, ackKey(offer));
    }

    private static long ackKey(Assignment offer) {
        return offer == null ? 0 : offer.getId();
    }

    /** Every notice, newest first, with who has acknowledged it. */
    public List<DispatcherNoticeView> dispatcherViews(HelpRequest incident) {
        List<Assignment> offers = assignmentRepository.findByRequestId(incident.getId()).stream()
                .sorted(Comparator.comparing(Assignment::getId))
                .toList();
        List<IncidentNotice> notices = noticeRepository.findByRequestIdOrderByIdDesc(incident.getId());
        List<DispatcherNoticeView> views = new ArrayList<>();
        for (int i = 0; i < notices.size(); i++) {
            IncidentNotice notice = notices.get(i);
            boolean isCurrent = i == 0;
            boolean isFirst = i == notices.size() - 1;
            views.add(new DispatcherNoticeView(notice.getId(), notice.getKind(), notice.getInstruction(),
                    notice.getMessageKey(), meetingPoint(notice), notice.getCreatedAt(),
                    ackViews(notice, isCurrent, isFirst, offers)));
        }
        return views;
    }

    private List<AckView> ackViews(IncidentNotice notice, boolean isCurrent, boolean isFirst,
                                   List<Assignment> offers) {
        Map<PartyRole, Map<Long, Instant>> acknowledged = ackRepository.findByNoticeId(notice.getId()).stream()
                .collect(Collectors.groupingBy(NoticeAck::getParty,
                        Collectors.toMap(NoticeAck::getOfferId, NoticeAck::getAcknowledgedAt)));

        // Old notices no longer need an answer, and neither does anything on a finished incident.
        boolean mayBeOverdue = isCurrent && notice.getRequest().getStatus() != RequestStatus.COMPLETED;

        List<AckView> views = new ArrayList<>();
        for (PartyRole party : PartyRole.values()) {
            Map<Long, Instant> times = acknowledged.getOrDefault(party, Map.of());
            if (party != PartyRole.VOLUNTEER) {
                Instant acknowledgedAt = times.get(ackKey(null));
                // Nobody may have opened these links yet when the first notice appears, so that one is never late.
                boolean overdue = !isFirst && isLate(notice.getCreatedAt());
                views.add(new AckView(party, null, null, acknowledgedAt,
                        mayBeOverdue && acknowledgedAt == null && overdue));
                continue;
            }
            for (Assignment offer : offers) {
                Instant acknowledgedAt = times.get(offer.getId());
                boolean onIncident = isCurrent && offer.getsNotices();
                if (onIncident || acknowledgedAt != null) {
                    boolean overdue = onIncident && isLate(later(notice.getCreatedAt(), offer.getAcceptedAt()));
                    views.add(new AckView(party, offer.getId(), offer.getVolunteer().getName(), acknowledgedAt,
                            mayBeOverdue && acknowledgedAt == null && overdue));
                }
            }
        }
        return views;
    }

    private boolean isLate(Instant start) {
        return clock.instant().isAfter(start.plus(properties.ackTimeout()));
    }

    private static Instant later(Instant a, Instant b) {
        return b != null && b.isAfter(a) ? b : a;
    }

    private static MeetingPoint meetingPoint(IncidentNotice notice) {
        if (notice.getMeetingLatitude() == null) {
            return null;
        }
        return new MeetingPoint(notice.getMeetingNodeId(),
                new GeoPoint(notice.getMeetingLatitude(), notice.getMeetingLongitude()), notice.getMeetingLabel());
    }
}
