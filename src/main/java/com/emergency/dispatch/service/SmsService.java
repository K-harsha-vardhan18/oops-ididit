package com.emergency.dispatch.service;

import com.emergency.dispatch.config.DispatchProperties;
import com.emergency.dispatch.entity.Assignment;
import com.emergency.dispatch.entity.HelpRequest;
import com.emergency.dispatch.entity.MockSms;
import com.emergency.dispatch.entity.enums.PartyRole;
import com.emergency.dispatch.entity.enums.SmsDirection;
import com.emergency.dispatch.repository.MockSmsRepository;
import com.emergency.dispatch.util.LinkPaths;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/**
 * MOCK: writes simulated text messages to the outbox. Nothing is ever sent to a phone.
 * The texts are English for everyone, because no checked Hindi text exists for them yet.
 */
@Service
@RequiredArgsConstructor
public class SmsService {

    private static final String DEMO = "DEMO MESSAGE, not a real emergency service. ";

    private final MockSmsRepository smsRepository;
    private final DispatchProperties properties;
    private final Clock clock;

    @Transactional
    public void sendReporterLink(HelpRequest incident) {
        send(incident, PartyRole.REPORTER, incident.getReporterPhone(), LinkPaths.reporter(incident),
                "Open this link to share where the accident is and answer four questions:");
    }

    @Transactional
    public void sendOffer(Assignment offer) {
        send(offer.getRequest(), PartyRole.VOLUNTEER, offer.getVolunteer().getPhoneNumber(), LinkPaths.volunteer(offer),
                "Someone needs help near you. Open this link to accept or reject. You have %d seconds:"
                        .formatted(properties.offerTimeout().toSeconds()));
    }

    /** Says only that something changed. The page itself shows the new instruction. */
    @Transactional
    public void sendChanged(Assignment offer) {
        send(offer.getRequest(), PartyRole.VOLUNTEER, offer.getVolunteer().getPhoneNumber(), LinkPaths.volunteer(offer),
                "Something changed for the accident you are helping with. Open this link to read it:");
    }

    /** A message that came in and was understood. The body holds a token: show it only behind the PIN. */
    @Transactional
    public void saveInbound(HelpRequest incident, PartyRole party, String phoneNumber, String body) {
        smsRepository.save(MockSms.builder()
                .request(incident)
                .direction(SmsDirection.INBOUND)
                .party(party)
                .phoneNumber(phoneNumber)
                .body(body)
                .createdAt(clock.instant())
                .build());
    }

    private void send(HelpRequest incident, PartyRole party, String phoneNumber, String path, String text) {
        String baseUrl = properties.publicBaseUrl().replaceAll("/+$", "");
        smsRepository.save(MockSms.builder()
                .request(incident)
                .direction(SmsDirection.OUTBOUND)
                .party(party)
                .phoneNumber(phoneNumber)
                .body(DEMO + text + " " + baseUrl + path)
                .linkPath(path)
                .createdAt(clock.instant())
                .build());
    }
}
