package com.emergency.dispatch.service;

import com.emergency.dispatch.dto.incident.AnswerRequest;
import com.emergency.dispatch.dto.incident.AnswerView;
import com.emergency.dispatch.entity.HelpRequest;
import com.emergency.dispatch.entity.IncidentAnswer;
import com.emergency.dispatch.entity.enums.AnswerSource;
import com.emergency.dispatch.entity.enums.AnswerValue;
import com.emergency.dispatch.entity.enums.QuestionKey;
import com.emergency.dispatch.repository.IncidentAnswerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** The four answers about the victim. The rules are in section 4 of docs/INTERFACES.md. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AnswerService {

    private final IncidentAnswerRepository answerRepository;
    private final Clock clock;

    @Transactional
    public void record(HelpRequest incident, AnswerSource source, AnswerRequest answer) {
        answerRepository.save(IncidentAnswer.builder()
                .request(incident)
                .question(answer.question())
                .value(answer.value())
                .source(source)
                .answeredAt(answer.answeredAt())
                .receivedAt(clock.instant())
                .build());
    }

    /** Marks answers as shown on the dispatcher's screen. Ids from other incidents are ignored. */
    @Transactional
    public void markSeen(Long incidentId, Collection<Long> answerIds) {
        answerRepository.findByRequestIdOrderByIdAsc(incidentId).stream()
                .filter(answer -> answerIds.contains(answer.getId()) && answer.getSeenAt() == null)
                .forEach(answer -> answer.setSeenAt(clock.instant()));
    }

    /** Every answer, oldest first. */
    public List<IncidentAnswer> all(Long incidentId) {
        return answerRepository.findByRequestIdOrderByIdAsc(incidentId);
    }

    /** The answer that counts per question: the volunteer's newest, or else the reporter's newest. */
    public static Map<QuestionKey, IncidentAnswer> current(List<IncidentAnswer> oldestFirst) {
        Map<QuestionKey, IncidentAnswer> result = newestFrom(AnswerSource.REPORTER, oldestFirst);
        result.putAll(newestFrom(AnswerSource.VOLUNTEER, oldestFirst));
        return result;
    }

    public static Map<QuestionKey, IncidentAnswer> newestFrom(AnswerSource source, List<IncidentAnswer> oldestFirst) {
        Map<QuestionKey, IncidentAnswer> result = new EnumMap<>(QuestionKey.class);
        oldestFirst.stream()
                .filter(answer -> answer.getSource() == source)
                .forEach(answer -> result.put(answer.getQuestion(), answer));
        return result;
    }

    /**
     * True if the reporter has given a worse answer after the volunteer's better one. The volunteer's still
     * counts, but the dispatcher must know about it.
     */
    public static boolean reporterSaysWorse(List<IncidentAnswer> oldestFirst) {
        Map<QuestionKey, IncidentAnswer> volunteers = newestFrom(AnswerSource.VOLUNTEER, oldestFirst);
        return newestFrom(AnswerSource.REPORTER, oldestFirst).values().stream().anyMatch(reporters -> {
            IncidentAnswer counts = volunteers.get(reporters.getQuestion());
            return counts != null && counts.getId() < reporters.getId() && isWorse(reporters) && !isWorse(counts);
        });
    }

    /** "Not sure" always counts as the worse answer. */
    public static boolean isWorse(IncidentAnswer answer) {
        if (answer.getValue() == AnswerValue.NOT_SURE) {
            return true;
        }
        return switch (answer.getQuestion()) {
            case REACTS, BREATHING -> answer.getValue() == AnswerValue.NO;
            case BLEEDING, TRAPPED -> answer.getValue() == AnswerValue.YES;
        };
    }

    public static AnswerView toView(IncidentAnswer answer) {
        return new AnswerView(answer.getId(), answer.getQuestion(), answer.getValue(), answer.getSource(),
                answer.getAnsweredAt(), answer.getReceivedAt(), isWorse(answer), answer.getSeenAt() != null);
    }
}
