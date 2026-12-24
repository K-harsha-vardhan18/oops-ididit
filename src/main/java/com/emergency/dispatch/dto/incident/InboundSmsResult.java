package com.emergency.dispatch.dto.incident;

import com.emergency.dispatch.entity.enums.AnswerValue;
import com.emergency.dispatch.entity.enums.PartyRole;
import com.emergency.dispatch.entity.enums.QuestionKey;
import com.emergency.dispatch.routing.GeoPoint;

import java.util.List;

/**
 * MOCK: what was read from a simulated incoming message.
 *
 * @param party    who sent it: REPORTER or VOLUNTEER
 * @param location the location in the message, or null. A volunteer's is read but never used
 */
public record InboundSmsResult(PartyRole party, GeoPoint location, List<Answer> answers) {

    public record Answer(QuestionKey question, AnswerValue value) {
    }
}
