package com.emergency.dispatch.service;

import com.emergency.dispatch.dto.incident.AnswerRequest;
import com.emergency.dispatch.dto.incident.AnswerView;
import com.emergency.dispatch.entity.Assignment;
import com.emergency.dispatch.entity.HelpRequest;
import com.emergency.dispatch.entity.IncidentAnswer;
import com.emergency.dispatch.entity.Volunteer;
import com.emergency.dispatch.entity.enums.AnswerSource;
import com.emergency.dispatch.entity.enums.AnswerValue;
import com.emergency.dispatch.entity.enums.AssignmentStatus;
import com.emergency.dispatch.entity.enums.QuestionKey;
import com.emergency.dispatch.repository.AssignmentRepository;
import com.emergency.dispatch.repository.IncidentAnswerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** The four answers about the victim. The rules are in section 4 of docs/INTERFACES.md. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AnswerService {

    private final IncidentAnswerRepository answerRepository;
    private final AssignmentRepository assignmentRepository;
    private final Clock clock;

    /** @param offer the volunteer's offer, or null if the reporter answered */
    @Transactional
    public void record(HelpRequest incident, Assignment offer, AnswerRequest answer) {
        answerRepository.save(IncidentAnswer.builder()
                .request(incident)
                .question(answer.question())
                .value(answer.value())
                .source(offer == null ? AnswerSource.REPORTER : AnswerSource.VOLUNTEER)
                .offer(offer)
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

    /** The answer that counts per question: the volunteers' worst, or else the reporter's newest. */
    public Map<QuestionKey, IncidentAnswer> current(Long incidentId) {
        List<IncidentAnswer> answers = all(incidentId);
        Map<QuestionKey, IncidentAnswer> result = newestFromReporter(answers);
        result.putAll(worstFromVolunteers(incidentId, answers));
        return result;
    }

    /**
     * Each volunteer's newest answer, and the worse one if they differ. Those of someone who has left are
     * ignored only if a volunteer who is still there has answered the same question.
     */
    private Map<QuestionKey, IncidentAnswer> worstFromVolunteers(Long incidentId, List<IncidentAnswer> oldestFirst) {
        Set<Long> stillThere = assignmentRepository.findByRequestId(incidentId).stream()
                .filter(offer -> offer.getStatus() == AssignmentStatus.COMPLETED || offer.getsNotices())
                .map(offer -> offer.getVolunteer().getId())
                .collect(Collectors.toSet());
        Map<QuestionKey, IncidentAnswer> result = new EnumMap<>(QuestionKey.class);
        for (QuestionKey question : QuestionKey.values()) {
            Map<Long, IncidentAnswer> newest = new HashMap<>();
            oldestFirst.stream()
                    .filter(answer -> answer.getSource() == AnswerSource.VOLUNTEER && answer.getQuestion() == question)
                    .forEach(answer -> newest.put(volunteerId(answer), answer));
            if (newest.keySet().stream().anyMatch(stillThere::contains)) {
                newest.keySet().retainAll(stillThere);
            }
            newest.values().stream()
                    .max(Comparator.comparing(AnswerService::isWorse).thenComparing(IncidentAnswer::getId))
                    .ifPresent(worst -> result.put(question, worst));
        }
        return result;
    }

    public static Map<QuestionKey, IncidentAnswer> newestFromReporter(List<IncidentAnswer> oldestFirst) {
        return newest(oldestFirst, answer -> answer.getSource() == AnswerSource.REPORTER);
    }

    /** One volunteer's own newest answers. */
    public static Map<QuestionKey, IncidentAnswer> newestFrom(Volunteer volunteer, List<IncidentAnswer> oldestFirst) {
        return newest(oldestFirst, answer -> answer.getSource() == AnswerSource.VOLUNTEER
                && volunteerId(answer).equals(volunteer.getId()));
    }

    private static Map<QuestionKey, IncidentAnswer> newest(List<IncidentAnswer> oldestFirst,
                                                           Predicate<IncidentAnswer> from) {
        Map<QuestionKey, IncidentAnswer> result = new EnumMap<>(QuestionKey.class);
        oldestFirst.stream().filter(from).forEach(answer -> result.put(answer.getQuestion(), answer));
        return result;
    }

    private static Long volunteerId(IncidentAnswer answer) {
        return answer.getOffer().getVolunteer().getId();
    }

    /**
     * True if the reporter has given a worse answer after a volunteer's better one. The volunteer's still
     * counts, but the dispatcher must know about it.
     */
    public boolean reporterSaysWorse(Long incidentId) {
        List<IncidentAnswer> answers = all(incidentId);
        Map<QuestionKey, IncidentAnswer> volunteers = worstFromVolunteers(incidentId, answers);
        return newestFromReporter(answers).values().stream().anyMatch(reporters -> {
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
                answer.getOffer() == null ? null : answer.getOffer().getId(),
                answer.getAnsweredAt(), answer.getReceivedAt(), isWorse(answer), answer.getSeenAt() != null);
    }
}
