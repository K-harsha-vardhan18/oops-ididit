package com.emergency.dispatch.dto.incident;

import com.emergency.dispatch.entity.enums.InstructionType;
import jakarta.validation.constraints.NotNull;

/**
 * MEET needs both flags: the confirm step, and answers confirmed by voice on the phone.
 *
 * @param noticeId the newest notice the dispatcher saw. If there is a newer one, MEET is refused. Optional
 */
public record InstructionRequest(@NotNull InstructionType instruction, boolean confirmed,
                                 boolean answersConfirmedByVoice, Long noticeId) {
}
