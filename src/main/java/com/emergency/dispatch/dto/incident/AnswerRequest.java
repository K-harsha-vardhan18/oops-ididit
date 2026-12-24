package com.emergency.dispatch.dto.incident;

import com.emergency.dispatch.entity.enums.AnswerValue;
import com.emergency.dispatch.entity.enums.QuestionKey;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

/** @param answeredAt optional; when the person tapped, if the answer was sent later */
public record AnswerRequest(@NotNull QuestionKey question, @NotNull AnswerValue value, Instant answeredAt) {
}
