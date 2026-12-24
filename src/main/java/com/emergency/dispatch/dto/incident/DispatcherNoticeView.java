package com.emergency.dispatch.dto.incident;

import com.emergency.dispatch.entity.enums.InstructionType;
import com.emergency.dispatch.entity.enums.NoticeKind;
import com.emergency.dispatch.routing.MeetingPoint;

import java.time.Instant;
import java.util.List;

/** A notice and who has acknowledged it. */
public record DispatcherNoticeView(Long id, NoticeKind kind, InstructionType instruction, String messageKey,
                                   MeetingPoint meetingPoint, Instant createdAt, List<AckView> acks) {
}
