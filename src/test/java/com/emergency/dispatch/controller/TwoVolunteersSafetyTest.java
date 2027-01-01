package com.emergency.dispatch.controller;

import com.emergency.dispatch.entity.Volunteer;
import com.emergency.dispatch.entity.enums.AssignmentStatus;
import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.entity.enums.VolunteerStatus;
import com.emergency.dispatch.support.IncidentTestBase;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The safety rules with two volunteers on one incident, section 4 of CONTRACT-2.md. */
class TwoVolunteersSafetyTest extends IncidentTestBase {

    private Volunteer helper;
    private Volunteer driver;
    private Raised incident;
    private String helperToken;
    private String driverToken;

    /** The helper is nearer. Both have accepted and nobody has arrived. */
    @BeforeEach
    void bothHaveAccepted() throws Exception {
        helper = volunteer(1, Tier.HELPER, 1);
        driver = volunteer(2, Tier.TRANSPORTER, 5);
        incident = raise();
        helperToken = accept(incident.id(), helper);
        driverToken = accept(incident.id(), driver);
    }

    private void answers(String token, String question, String value) throws Exception {
        ok(volunteerPost(token, "answers", "{\"question\":\"%s\",\"value\":\"%s\"}".formatted(question, value)));
    }

    private void reporterAnswers(String question, String value) throws Exception {
        ok(call("POST", "/api/reporter/" + incident.reporterToken() + "/answers",
                "{\"question\":\"%s\",\"value\":\"%s\"}".formatted(question, value)));
    }

    private String counts(String question) throws Exception {
        for (JsonNode answer : detail(incident.id()).get("currentAnswers")) {
            if (answer.get("question").asText().equals(question)) {
                return answer.get("value").asText();
            }
        }
        return "none";
    }

    private List<String> blockers() throws Exception {
        List<String> names = new ArrayList<>();
        detail(incident.id()).get("meetBlockers").forEach(blocker -> names.add(blocker.asText()));
        return names;
    }

    private String instruction() throws Exception {
        return detail(incident.id()).at("/summary/instruction").asText();
    }

    private JsonNode page(String token) throws Exception {
        return ok(call("GET", "/api/volunteer/" + token, null));
    }

    private JsonNode reporterPage() throws Exception {
        return ok(call("GET", "/api/reporter/" + incident.reporterToken(), null));
    }

    private void sendMeet() throws Exception {
        for (String token : List.of(helperToken, driverToken)) {
            ok(volunteerPost(token, "arrived", null));
            answers(token, "TRAPPED", "NO");
        }
        ok(dispatcherPost(incident.id(), "instructions", CONFIRMED_MEET));
    }

    // ---- Rule 1: the worse answer counts ----

    @Test
    void ifTheTwoDiffer_theWorseAnswerCounts_whoeverGaveItAndWhenever() throws Exception {
        answers(helperToken, "BREATHING", "NO");
        answers(driverToken, "BREATHING", "YES");
        assertEquals("NO", counts("BREATHING"));
        assertTrue(detail(incident.id()).at("/summary/breathingAlert").asBoolean());

        answers(driverToken, "BLEEDING", "YES");
        answers(helperToken, "BLEEDING", "NO");
        assertEquals("YES", counts("BLEEDING"));

        answers(helperToken, "REACTS", "YES");
        answers(driverToken, "REACTS", "NOT_SURE");
        assertEquals("NOT_SURE", counts("REACTS"));

        // Each one's newest answer: the helper now agrees that the victim is breathing.
        answers(helperToken, "BREATHING", "YES");
        assertEquals("YES", counts("BREATHING"));
        assertFalse(detail(incident.id()).at("/summary/breathingAlert").asBoolean());
    }

    @Test
    void theAnswerOfSomeoneWhoLeftIsIgnoredOnlyIfTheOtherHasAnsweredTheSameQuestion() throws Exception {
        answers(helperToken, "BREATHING", "NO");
        answers(helperToken, "BLEEDING", "YES");
        answers(driverToken, "BLEEDING", "NO");
        ok(volunteerPost(helperToken, "cancel", "{}"));

        assertEquals("NO", counts("BLEEDING"));
        assertEquals("NO", counts("BREATHING"));
        answers(driverToken, "BREATHING", "YES");
        assertEquals("YES", counts("BREATHING"));
    }

    @Test
    void eachVolunteerSeesTheirOwnAnswersApartFromTheOnesThatCount() throws Exception {
        answers(helperToken, "BREATHING", "NO");
        answers(driverToken, "BREATHING", "YES");
        assertEquals("YES", page(driverToken).at("/ownAnswers/0/value").asText());
        assertEquals("NO", page(driverToken).at("/answers/0/value").asText());
        assertEquals("NO", page(helperToken).at("/ownAnswers/0/value").asText());
    }

    // ---- Rule 2: Meet depends on the driver ----

    @Test
    void meetIsRefusedWhenOnlyTheOtherVolunteerHasArrivedAndAnswered() throws Exception {
        ok(volunteerPost(helperToken, "arrived", null));
        answers(helperToken, "TRAPPED", "NO");
        reporterAnswers("TRAPPED", "NO");
        assertEquals(List.of("VOLUNTEER_NOT_ARRIVED", "TRAPPED_NOT_ANSWERED"), blockers());
        assertRefused(409, "MEET_BLOCKED", dispatcherPost(incident.id(), "instructions", CONFIRMED_MEET));

        // Arriving is not enough: the driver must have looked for themselves.
        ok(volunteerPost(driverToken, "arrived", null));
        assertEquals(List.of("TRAPPED_NOT_ANSWERED"), blockers());
        assertRefused(409, "MEET_BLOCKED", dispatcherPost(incident.id(), "instructions", CONFIRMED_MEET));
        assertEquals("STAY", instruction());

        answers(driverToken, "TRAPPED", "NO");
        assertEquals(List.of(), blockers());
        ok(dispatcherPost(incident.id(), "instructions", CONFIRMED_MEET));
    }

    @Test
    void theDriversAnswerFromBeforeTheyArrivedDoesNotAllowMeet() throws Exception {
        answers(driverToken, "TRAPPED", "NO");
        clock.advance(Duration.ofSeconds(1));
        ok(volunteerPost(driverToken, "arrived", null));
        assertEquals(List.of("TRAPPED_NOT_ANSWERED"), blockers());
    }

    @Test
    void ifTheOtherVolunteerSaysTrappedOrNotSure_meetIsRefused() throws Exception {
        ok(volunteerPost(driverToken, "arrived", null));
        answers(driverToken, "TRAPPED", "NO");
        for (String worse : List.of("YES", "NOT_SURE")) {
            answers(helperToken, "TRAPPED", worse);
            assertEquals(List.of("TRAPPED"), blockers());
            assertRefused(409, "MEET_BLOCKED", dispatcherPost(incident.id(), "instructions", CONFIRMED_MEET));
        }
    }

    @Test
    void theDriverAloneIsEnough_theOtherNeedNotHaveArrived() throws Exception {
        ok(volunteerPost(driverToken, "arrived", null));
        answers(driverToken, "TRAPPED", "NO");
        ok(dispatcherPost(incident.id(), "instructions", CONFIRMED_MEET));
        assertEquals("Demo Volunteer 2", detail(incident.id()).at("/meetDriver/volunteerName").asText());
    }

    // ---- Rules 3 and 7: who is told what, and only by a person ----

    @Test
    void onlyTheDriverIsToldToDrive_andTheAppNeverSendsMeetByItself() throws Exception {
        for (String token : List.of(helperToken, driverToken)) {
            ok(volunteerPost(token, "arrived", null));
            answers(token, "TRAPPED", "NO");
        }
        clock.advance(Duration.ofMinutes(5));
        triggers.checkOffers();
        assertEquals("STAY", instruction());

        ok(dispatcherPost(incident.id(), "instructions", CONFIRMED_MEET));

        JsonNode drivers = page(driverToken);
        assertEquals("notice.meet", drivers.at("/notice/messageKey").asText());
        assertEquals("node-7", drivers.at("/notice/meetingPoint/nodeId").asText());
        assertFalse(drivers.get("routeToMeetingPoint").isEmpty());
        JsonNode others = page(helperToken);
        assertEquals("notice.meet.other", others.at("/notice/messageKey").asText());
        assertTrue(others.at("/notice/meetingPoint").isNull());
        assertTrue(others.get("routeToMeetingPoint").isEmpty());
    }

    // ---- Rule 4: each one acknowledges ----

    @Test
    void eachVolunteerAcknowledgesSeparately_andTheDispatcherSeesWhoHasNot() throws Exception {
        sendMeet();
        String ack = "{\"noticeId\":" + page(helperToken).at("/notice/id").asLong() + "}";
        ok(volunteerPost(helperToken, "acks", ack));
        assertTrue(page(helperToken).at("/notice/acknowledged").asBoolean());
        assertFalse(page(driverToken).at("/notice/acknowledged").asBoolean());

        clock.advance(Duration.ofSeconds(31));
        assertEquals(List.of("Demo Volunteer 2"), lateVolunteers());
        ok(volunteerPost(driverToken, "acks", ack));
        assertEquals(List.of(), lateVolunteers());
    }

    private List<String> lateVolunteers() throws Exception {
        List<String> late = new ArrayList<>();
        for (JsonNode ack : detail(incident.id()).at("/notices/0/acks")) {
            if (ack.get("party").asText().equals("VOLUNTEER") && ack.get("overdue").asBoolean()) {
                late.add(ack.get("volunteerName").asText());
            }
        }
        return late;
    }

    // ---- Rule 5: if either leaves, everyone goes back to Stay ----

    @Test
    void ifTheDriverLeaves_everyoneGoesBackToStay() throws Exception {
        sendMeet();
        ok(volunteerPost(driverToken, "cancel", "{}"));
        assertEveryoneIsToldToStay(helperToken);
        assertRefused(409, "MEET_BLOCKED", dispatcherPost(incident.id(), "instructions", CONFIRMED_MEET));
    }

    @Test
    void ifTheOtherVolunteerLeaves_everyoneGoesBackToStayToo() throws Exception {
        sendMeet();
        ok(volunteerPost(helperToken, "cancel", "{}"));
        assertEveryoneIsToldToStay(driverToken);
        assertTrue(page(driverToken).get("routeToMeetingPoint").isEmpty());
    }

    private void assertEveryoneIsToldToStay(String stillThere) throws Exception {
        for (JsonNode page : List.of(page(stillThere), reporterPage(),
                ok(call("GET", "/api/ambulance/" + incident.ambulanceToken(), null)))) {
            assertEquals("STAY", page.at("/notice/instruction").asText());
            assertEquals("notice.volunteerChanged", page.at("/notice/messageKey").asText());
            assertFalse(page.at("/notice/acknowledged").asBoolean());
        }
        assertEquals("ASSIGNED", detail(incident.id()).at("/summary/status").asText());
    }

    // ---- Rule 6: who can complete ----

    @Test
    void afterMeet_theOtherVolunteerCannotComplete_butTheDriverCan() throws Exception {
        sendMeet();
        assertRefused(409, "NOT_THE_DRIVER", volunteerPost(helperToken, "complete", null));
        assertEquals("ASSIGNED", detail(incident.id()).at("/summary/status").asText());

        ok(volunteerPost(driverToken, "complete", null));
        assertEquals("COMPLETED", detail(incident.id()).at("/summary/status").asText());
        assertEquals(AssignmentStatus.COMPLETED, offerStatus(helperToken));
        assertEquals(VolunteerStatus.AVAILABLE, statusOf(helper));
        assertEquals(VolunteerStatus.AVAILABLE, statusOf(driver));
    }

    @Test
    void afterMeet_theDispatcherCanComplete() throws Exception {
        sendMeet();
        ok(dispatcherPost(incident.id(), "complete", null));
        assertEquals("COMPLETED", detail(incident.id()).at("/summary/status").asText());
    }

    @Test
    void withoutMeet_eitherVolunteerCanComplete() throws Exception {
        ok(volunteerPost(helperToken, "arrived", null));
        ok(volunteerPost(helperToken, "complete", null));
        assertEquals("COMPLETED", detail(incident.id()).at("/summary/status").asText());
    }

    // ---- Section 5 ----

    @Test
    void theReporterIsToldAboutWhoeverArrivesFirst() throws Exception {
        assertEquals("ON_THE_WAY", reporterPage().get("volunteer").asText());
        ok(volunteerPost(helperToken, "arrived", null));
        assertEquals("ARRIVED", reporterPage().get("volunteer").asText());
        // The first to arrive leaves; the driver is still on the way.
        ok(volunteerPost(helperToken, "cancel", "{}"));
        assertEquals("ON_THE_WAY", reporterPage().get("volunteer").asText());
    }

    @Test
    void someoneBeingAskedSeesNothing_evenIfAnotherVolunteerIsAlreadyThere() throws Exception {
        answers(helperToken, "BREATHING", "NO");
        ok(volunteerPost(driverToken, "cancel", "{}"));
        Volunteer next = volunteer(3, Tier.TRANSPORTER, 6);
        triggers.checkOffers();

        JsonNode offered = page(offerOf(incident.id(), next).getToken());
        assertTrue(offered.get("incidentLocation").isNull());
        assertTrue(offered.get("answers").isEmpty());
        assertTrue(offered.get("ownAnswers").isEmpty());
        assertTrue(offered.get("notice").isNull());
        assertFalse(offered.toString().contains("84.4"));
    }

    @Test
    void aChangedInstructionIsSentToBoth() throws Exception {
        int before = jdbc.queryForObject("SELECT COUNT(*) FROM mock_sms", Integer.class);
        ok(dispatcherPost(incident.id(), "instructions", "{\"instruction\":\"STAY\"}"));
        assertEquals(before + 2, jdbc.queryForObject("SELECT COUNT(*) FROM mock_sms", Integer.class));
    }
}
