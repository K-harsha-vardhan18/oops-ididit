package com.emergency.dispatch.dto.incident;

import com.emergency.dispatch.entity.enums.InstructionType;
import jakarta.validation.constraints.NotNull;

/** MEET needs both flags: the confirm step, and answers confirmed by voice on the phone. */
public record InstructionRequest(@NotNull InstructionType instruction, boolean confirmed,
                                 boolean answersConfirmedByVoice) {
}
