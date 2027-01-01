package com.emergency.dispatch.dto.incident;

import com.emergency.dispatch.entity.enums.InstructionType;
import com.emergency.dispatch.entity.enums.NoticeKind;
import com.emergency.dispatch.routing.MeetingPoint;

import java.time.Instant;

/** The newest notice, as one party sees it. */
public record NoticeView(Long id, NoticeKind kind, InstructionType instruction, String messageKey,
                         MeetingPoint meetingPoint, Instant createdAt, boolean acknowledged) {
}
