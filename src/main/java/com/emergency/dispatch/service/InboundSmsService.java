package com.emergency.dispatch.service;

import com.emergency.dispatch.dto.incident.AnswerRequest;
import com.emergency.dispatch.dto.incident.InboundSmsRequest;
import com.emergency.dispatch.dto.incident.InboundSmsResult;
import com.emergency.dispatch.entity.HelpRequest;
import com.emergency.dispatch.entity.enums.AnswerValue;
import com.emergency.dispatch.entity.enums.PartyRole;
import com.emergency.dispatch.entity.enums.QuestionKey;
import com.emergency.dispatch.exception.BusinessException;
import com.emergency.dispatch.exception.ErrorCodes;
import com.emergency.dispatch.repository.HelpRequestRepository;
import com.emergency.dispatch.routing.GeoPoint;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * MOCK: reads a text message sent when the web page could not reach the server. The format is in
 * section 6 of docs/INTERFACES.md: {@code MTA1 <token> <latitude>,<longitude> R=Y B=N H=? T=N}.
 *
 * <p>It only translates the message into the calls the web pages make, so the same rules apply. Either
 * all of a message counts or none of it. Never log the message: it contains a secret token.
 */
@Service
@RequiredArgsConstructor
public class InboundSmsService {

    private static final String NUMBER = "-?\\d{1,3}(?:\\.\\d{1,20})?";
    private static final Pattern FORMAT = Pattern.compile(
            "MTA1 (?<token>[\\w-]{1,100}) (?:-|(?<latitude>" + NUMBER + "),(?<longitude>" + NUMBER + "))"
                    + "(?<answers>(?: [RBHT]=[YN?])*)");

    private static final Map<Character, QuestionKey> QUESTIONS = Map.of(
            'R', QuestionKey.REACTS, 'B', QuestionKey.BREATHING, 'H', QuestionKey.BLEEDING, 'T', QuestionKey.TRAPPED);
    private static final Map<Character, AnswerValue> VALUES = Map.of(
            'Y', AnswerValue.YES, 'N', AnswerValue.NO, '?', AnswerValue.NOT_SURE);

    private final HelpRequestRepository helpRequestRepository;
    private final LinkService links;
    private final DispatchService dispatch;
    private final IncidentService incidents;
    private final SmsService smsService;

    @Transactional
    public InboundSmsResult receive(InboundSmsRequest sms) {
        Matcher message = FORMAT.matcher(sms.body().strip().replaceAll("\\s+", " "));
        if (!message.matches()) {
            throw notUnderstood();
        }
        GeoPoint location = location(message);
        List<InboundSmsResult.Answer> answers = answers(message.group("answers"));
        String token = message.group("token");

        Optional<Long> reported = helpRequestRepository.findIdByReporterToken(token);
        PartyRole party = reported.isPresent() ? PartyRole.REPORTER : PartyRole.VOLUNTEER;
        HelpRequest incident = reported.isPresent()
                ? fromReporter(reported.get(), location, answers)
                : fromVolunteer(links.offerIdForVolunteer(token), answers);
        smsService.saveInbound(incident, party, sms.from(), sms.body());
        return new InboundSmsResult(party, location, answers);
    }

    private HelpRequest fromReporter(Long incidentId, GeoPoint location, List<InboundSmsResult.Answer> answers) {
        // Checked here too, so that a message without answers is also refused once the incident is closed.
        HelpRequest incident = dispatch.lockOpenIncident(incidentId);
        // The message may have been written long ago, so it never replaces a place that is already known.
        if (location != null && DispatchService.locationOf(incident).isEmpty()) {
            dispatch.changeLocation(incidentId, location);
        }
        answers.forEach(answer -> incidents.answerByReporter(incidentId, toRequest(answer)));
        return incident;
    }

    /** Only the dispatcher and the reporter can change the location, as on the web pages. */
    private HelpRequest fromVolunteer(Long offerId, List<InboundSmsResult.Answer> answers) {
        HelpRequest incident = dispatch.lockAcceptedOffer(offerId).getRequest();
        answers.forEach(answer -> incidents.answerByVolunteer(offerId, toRequest(answer)));
        return incident;
    }

    /** The message does not say when the person tapped. */
    private static AnswerRequest toRequest(InboundSmsResult.Answer answer) {
        return new AnswerRequest(answer.question(), answer.value(), null);
    }

    private static GeoPoint location(Matcher message) {
        if (message.group("latitude") == null) {
            return null;
        }
        double latitude = Double.parseDouble(message.group("latitude"));
        double longitude = Double.parseDouble(message.group("longitude"));
        if (Math.abs(latitude) > 90 || Math.abs(longitude) > 180) {
            throw notUnderstood();
        }
        return new GeoPoint(latitude, longitude);
    }

    private static List<InboundSmsResult.Answer> answers(String text) {
        List<InboundSmsResult.Answer> answers = new ArrayList<>();
        Set<QuestionKey> answered = EnumSet.noneOf(QuestionKey.class);
        // Each answer is a space followed by, for example, R=Y.
        for (int i = 0; i < text.length(); i += 4) {
            QuestionKey question = QUESTIONS.get(text.charAt(i + 1));
            if (!answered.add(question)) {
                throw notUnderstood(); // Two answers to one question: do not guess which is right.
            }
            answers.add(new InboundSmsResult.Answer(question, VALUES.get(text.charAt(i + 3))));
        }
        return answers;
    }

    private static BusinessException notUnderstood() {
        return new BusinessException("The message does not have the expected format", HttpStatus.BAD_REQUEST,
                ErrorCodes.SMS_NOT_UNDERSTOOD);
    }
}
