package com.emergency.dispatch.dto.incident;

import com.emergency.dispatch.entity.enums.AnswerSource;
import com.emergency.dispatch.entity.enums.AnswerValue;
import com.emergency.dispatch.entity.enums.QuestionKey;

import java.time.Instant;

/**
 * @param worse            true if the answer is the worse one; NOT_SURE always counts as worse
 * @param seenByDispatcher drives the "Dispatcher received" message
 */
public record AnswerView(Long id, QuestionKey question, AnswerValue value, AnswerSource source, Long offerId,
                         Instant answeredAt, Instant receivedAt, boolean worse, boolean seenByDispatcher) {
}
