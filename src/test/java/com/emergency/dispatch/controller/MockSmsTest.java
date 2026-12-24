package com.emergency.dispatch.controller;

import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.support.IncidentTestBase;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Milestone M6 on the server: a simulated text message from a phone without internet. */
@ExtendWith(OutputCaptureExtension.class)
class MockSmsTest extends IncidentTestBase {

    private static final String PATH = "/api/mock/sms/inbound";

    private String json(String body) throws Exception {
        return json.writeValueAsString(Map.of("from", "0000000099", "body", body));
    }

    private Reply receive(String body) throws Exception {
        return call("POST", PATH, json(body));
    }

    /** For example "BREATHING=NO", oldest first. */
    private static List<String> answers(JsonNode list) {
        List<String> result = new ArrayList<>();
        list.forEach(a -> result.add(a.get("question").asText() + "=" + a.get("value").asText()));
        return result;
    }

    private JsonNode outbox() throws Exception {
        return ok(call("GET", "/api/dispatcher/sms", null));
    }

    @Test
    void reportersMessageSetsTheLocationAndAnswers() throws Exception {
        volunteer(1, Tier.HELPER, 1);
        Raised incident = raise("{}");
        String body = "MTA1 " + incident.reporterToken() + " 21.0,84.4 R=Y B=N H=? T=N";

        JsonNode understood = ok(receive(body));
        List<String> expected = List.of("REACTS=YES", "BREATHING=NO", "BLEEDING=NOT_SURE", "TRAPPED=NO");
        assertEquals("REPORTER", understood.get("party").asText());
        assertEquals(21.0, understood.at("/location/latitude").asDouble());
        assertEquals(84.4, understood.at("/location/longitude").asDouble());
        assertEquals(expected, answers(understood.get("answers")));

        JsonNode detail = detail(incident.id());
        assertEquals(expected, answers(detail.get("answers")));
        assertEquals("REPORTER", detail.at("/answers/0/source").asText());
        assertEquals(84.4, detail.at("/summary/location/longitude").asDouble());
        assertTrue(detail.at("/summary/breathingAlert").asBoolean());
        // The first location starts the search, exactly as on the web page.
        assertTrue(hasWaitingOffer(incident.id()));

        JsonNode stored = null;
        for (JsonNode sms : outbox()) {
            if (sms.get("direction").asText().equals("INBOUND")) {
                stored = sms;
            }
        }
        assertEquals(incident.id(), stored.get("incidentId").asLong());
        assertEquals("REPORTER", stored.get("party").asText());
        assertEquals("0000000099", stored.get("phoneNumber").asText());
        assertEquals(body, stored.get("body").asText());
        assertTrue(stored.get("linkPath").isNull());
    }

    @Test
    void missingAnswersAndLocationAreLeftAlone() throws Exception {
        Raised incident = raise();
        JsonNode understood = ok(receive("  MTA1 " + incident.reporterToken() + "  -  T=? \n"));
        assertTrue(understood.get("location").isNull());
        assertEquals(List.of("TRAPPED=NOT_SURE"), answers(understood.get("answers")));
        assertEquals(List.of("TRAPPED=NOT_SURE"), answers(detail(incident.id()).get("answers")));
        assertEquals(21.0, detail(incident.id()).at("/summary/location/latitude").asDouble());

        assertEquals(List.of(), answers(ok(receive("MTA1 " + incident.reporterToken() + " -")).get("answers")));
    }

    @Test
    void aLateMessageNeverMovesAnIncidentWhosePlaceIsKnown() throws Exception {
        Raised incident = raise();
        // Written before the dispatcher corrected the place, but read afterwards.
        ok(receive("MTA1 " + incident.reporterToken() + " 21.05,84.4 T=N"));
        assertEquals("notice.stay", detail(incident.id()).at("/notices/0/messageKey").asText());
        assertEquals(21.0, detail(incident.id()).at("/summary/location/latitude").asDouble());
        assertEquals(List.of("TRAPPED=NO"), answers(detail(incident.id()).get("answers")));
    }

    @Test
    void volunteersMessageCountsMore_butNeverChangesTheLocation() throws Exception {
        volunteer(1, Tier.HELPER, 1);
        Raised incident = raise();
        String token = acceptWaiting(incident.id());

        JsonNode understood = ok(receive("MTA1 " + token + " 21.1,84.5 B=Y"));
        assertEquals("VOLUNTEER", understood.get("party").asText());
        ok(receive("MTA1 " + incident.reporterToken() + " - B=N"));

        JsonNode detail = detail(incident.id());
        assertEquals(21.0, detail.at("/summary/location/latitude").asDouble());
        assertEquals("notice.stay", detail.at("/notices/0/messageKey").asText());
        assertEquals("VOLUNTEER", detail.at("/currentAnswers/0/source").asText());
        assertEquals("YES", detail.at("/currentAnswers/0/value").asText());
    }

    @Test
    void volunteerWhoHasNotAcceptedIsRefused() throws Exception {
        volunteer(1, Tier.HELPER, 1);
        Raised incident = raise();
        String token = waitingOffer(incident.id()).getToken();
        assertRefused(409, "OFFER_CLOSED", receive("MTA1 " + token + " - B=Y"));
        assertTrue(detail(incident.id()).get("answers").isEmpty());
    }

    @Test
    void closedIncidentRefusesTheWholeMessage() throws Exception {
        volunteer(1, Tier.HELPER, 1);
        Raised incident = raise();
        String offerToken = acceptWaiting(incident.id());
        ok(dispatcherPost(incident.id(), "complete", null));
        int messages = outbox().size();

        for (String token : List.of(incident.reporterToken(), offerToken)) {
            assertRefused(409, "INCIDENT_CLOSED", receive("MTA1 " + token + " 21.1,84.5 B=Y"));
            assertRefused(409, "INCIDENT_CLOSED", receive("MTA1 " + token + " -"));
        }
        assertTrue(detail(incident.id()).get("answers").isEmpty());
        assertEquals(21.0, detail(incident.id()).at("/summary/location/latitude").asDouble());
        assertEquals(messages, outbox().size());
    }

    @Test
    void wrongFormatIsNotUnderstood() throws Exception {
        Raised incident = raise();
        String start = "MTA1 " + incident.reporterToken();
        for (String body : List.of("Please help", start, "MTA2 " + incident.reporterToken() + " - R=Y",
                start + " R=Y", start + " - R=X", start + " - Q=Y", start + " - R=Y extra", start + " - R=YB=N",
                start + " - R=Y R=N", start + " 21.0", start + " 91.0,84.4", start + " 21.0,180.5",
                start + " 21.0, 84.4", start + " NaN,84.4")) {
            assertRefused(400, "SMS_NOT_UNDERSTOOD", receive(body));
        }
        assertTrue(detail(incident.id()).get("answers").isEmpty());
        assertTrue(outbox().isEmpty());

        assertEquals(400, receive(" ").status());
        assertEquals(400, call("POST", PATH, "{\"from\":\"12\",\"body\":\"MTA1 x -\"}").status());
        assertEquals(400, call("POST", PATH, "{}").status());
    }

    @Test
    void unknownTokenAndAmbulanceTokenAreRefused() throws Exception {
        Raised incident = raise();
        assertRefused(404, "LINK_NOT_FOUND", receive("MTA1 unknown - R=Y"));
        assertRefused(404, "LINK_NOT_FOUND", receive("MTA1 " + incident.ambulanceToken() + " - R=Y"));
    }

    @Test
    void needsThePin() throws Exception {
        Raised incident = raise();
        String body = json("MTA1 " + incident.reporterToken() + " - R=Y");
        assertRefused(401, "PIN_REQUIRED", call("POST", PATH, body, null));
        assertRefused(401, "PIN_REQUIRED", call("POST", PATH, body, "wrong"));
        assertTrue(detail(incident.id()).get("answers").isEmpty());
    }

    @Test
    void tokensAndPhoneNumbersAreNotLogged(CapturedOutput output) throws Exception {
        Raised incident = raise();
        ok(receive("MTA1 " + incident.reporterToken() + " - R=Y"));
        receive("MTA1 " + incident.reporterToken() + " - R=X");
        call("POST", PATH, "{\"from\":\"12\",\"body\":\"MTA1 " + incident.reporterToken() + " -\"}");
        ok(dispatcherPost(incident.id(), "complete", null));
        receive("MTA1 " + incident.reporterToken() + " - R=Y");
        for (String secret : List.of(incident.reporterToken(), "0000000099")) {
            assertFalse(output.getAll().contains(secret));
        }
    }
}
