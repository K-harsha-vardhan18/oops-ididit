package com.emergency.dispatch.controller;

import com.emergency.dispatch.entity.Volunteer;
import com.emergency.dispatch.entity.enums.AssignmentStatus;
import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.entity.enums.VolunteerStatus;
import com.emergency.dispatch.support.IncidentTestBase;
import com.emergency.dispatch.support.TestWorld;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Milestone M4 on the server: links, answers, safety rules, notices and simulated messages. */
@ExtendWith(OutputCaptureExtension.class)
class IncidentFlowTest extends IncidentTestBase {

    private static String answer(String question, String value) {
        return "{\"question\":\"%s\",\"value\":\"%s\"}".formatted(question, value);
    }

    private JsonNode reporter(Raised incident) throws Exception {
        return ok(call("GET", "/api/reporter/" + incident.reporterToken(), null));
    }

    private JsonNode volunteerPage(String token) throws Exception {
        return ok(call("GET", "/api/volunteer/" + token, null));
    }

    private void reporterAnswers(Raised incident, String question, String value) throws Exception {
        ok(call("POST", "/api/reporter/" + incident.reporterToken() + "/answers", answer(question, value)));
    }

    private List<String> blockers(Long incidentId) throws Exception {
        List<String> names = new ArrayList<>();
        detail(incidentId).get("meetBlockers").forEach(blocker -> names.add(blocker.asText()));
        return names;
    }

    private boolean overdue(Long incidentId, String party) throws Exception {
        for (JsonNode ack : detail(incidentId).at("/notices/0/acks")) {
            if (ack.get("party").asText().equals(party)) {
                return ack.get("overdue").asBoolean();
            }
        }
        throw new AssertionError(party + " is not asked to acknowledge");
    }

    private boolean isParty(Long incidentId, String party) throws Exception {
        return detail(incidentId).at("/notices/0/acks").findValuesAsText("party").contains(party);
    }

    /** A transporter has accepted and arrived, and nobody is trapped: Meet is allowed. */
    private String readyForMeet(Raised incident) throws Exception {
        String token = acceptWaiting(incident.id());
        ok(volunteerPost(token, "arrived", null));
        ok(volunteerPost(token, "answers", answer("TRAPPED", "NO")));
        return token;
    }

    // ---- Links ----

    @Test
    void aTokenOpensOnlyItsOwnIncidentAndOnlyItsOwnPage() throws Exception {
        volunteer(1, Tier.HELPER, 1);
        Raised one = raise();
        Raised two = raise("{\"location\":{\"latitude\":21.1,\"longitude\":84.5}}");
        assertEquals(21.0, reporter(one).at("/location/latitude").asDouble());
        assertEquals(21.1, reporter(two).at("/location/latitude").asDouble());

        reporterAnswers(one, "BREATHING", "NO");
        assertEquals(1, reporter(one).get("answers").size());
        assertEquals(0, reporter(two).get("answers").size());

        String offerToken = waitingOffer(one.id()).getToken();
        List<String> wrong = List.of(
                "/api/reporter/" + one.ambulanceToken(), "/api/reporter/" + offerToken, "/api/reporter/" + one.id(),
                "/api/ambulance/" + one.reporterToken(), "/api/ambulance/" + offerToken,
                "/api/volunteer/" + one.reporterToken(), "/api/volunteer/" + one.ambulanceToken(),
                "/api/reporter/unknown", "/api/volunteer/unknown", "/api/ambulance/unknown");
        for (String path : wrong) {
            assertRefused(404, "LINK_NOT_FOUND", call("GET", path, null));
        }
        // A notice of another incident cannot be acknowledged with this link.
        long othersNotice = reporter(two).at("/notice/id").asLong();
        assertRefused(409, "NOTICE_OUTDATED", call("POST", "/api/reporter/" + one.reporterToken() + "/acks",
                "{\"noticeId\":" + othersNotice + "}"));
    }

    @Test
    void reporterPageHasNoNamesOrPhoneNumbers() throws Exception {
        volunteer(1, Tier.HELPER, 1);
        Raised incident = raise("{\"location\":{\"latitude\":21.0,\"longitude\":84.4},\"reporterPhone\":\"0000000077\"}");
        acceptWaiting(incident.id());
        JsonNode page = reporter(incident);
        assertEquals("ON_THE_WAY", page.get("volunteer").asText());
        assertFalse(page.toString().contains("Demo Volunteer"));
        assertFalse(page.toString().contains("00000000"));
    }

    @Test
    void volunteerSeesNoPlaceBeforeAccepting_andNothingAboutTheVictimAfterwards() throws Exception {
        volunteer(1, Tier.HELPER, 5);
        Raised incident = raise();
        reporterAnswers(incident, "BREATHING", "NO");
        String token = waitingOffer(incident.id()).getToken();

        JsonNode offered = volunteerPage(token);
        assertEquals("ASSIGNED", offered.get("status").asText());
        assertEquals(5.0, offered.get("drivingMinutes").asDouble(), 0.01);
        assertTrue(offered.get("incidentLocation").isNull());
        assertTrue(offered.get("answers").isEmpty());
        assertTrue(offered.get("notice").isNull());
        assertFalse(offered.toString().contains("84.4"));

        JsonNode accepted = ok(volunteerPost(token, "accept", null));
        assertEquals(21.0, accepted.at("/incidentLocation/latitude").asDouble());
        assertEquals("BREATHING", accepted.at("/answers/0/question").asText());
        assertEquals("STAY", accepted.at("/notice/instruction").asText());

        ok(dispatcherPost(incident.id(), "cancel", "{\"reason\":\"Demo reason\"}"));
        JsonNode closed = volunteerPage(token);
        assertEquals("CANCELLED", closed.get("status").asText());
        assertTrue(closed.get("incidentLocation").isNull());
        assertTrue(closed.get("drivingMinutes").isNull());
        assertTrue(closed.get("answers").isEmpty());
        assertEquals("CANCELLED", closed.at("/notice/kind").asText());
    }

    /** They may already have the victim in the car, so they must read it, and the dispatcher must know. */
    @Test
    void volunteerWhoWasHelpingMustAcknowledgeTheCancellation() throws Exception {
        volunteer(1, Tier.TRANSPORTER, 1);
        volunteer(2, Tier.HELPER, 2);
        Raised incident = raise();
        String gaveUp = acceptWaiting(incident.id());
        clock.advance(Duration.ofSeconds(1));
        ok(volunteerPost(gaveUp, "cancel", "{}"));
        String helping = acceptWaiting(incident.id());
        clock.advance(Duration.ofSeconds(1));
        ok(dispatcherPost(incident.id(), "cancel", "{}"));

        clock.advance(Duration.ofSeconds(31));
        assertTrue(overdue(incident.id(), "VOLUNTEER"));
        String ack = "{\"noticeId\":" + volunteerPage(helping).at("/notice/id").asLong() + "}";
        assertTrue(volunteerPage(gaveUp).get("notice").isNull());
        assertRefused(409, "INCIDENT_CLOSED", volunteerPost(gaveUp, "acks", ack));
        assertTrue(ok(volunteerPost(helping, "acks", ack)).at("/notice/acknowledged").asBoolean());
        assertFalse(overdue(incident.id(), "VOLUNTEER"));
    }

    @Test
    void tokensAndPhoneNumbersAreNotLogged(CapturedOutput output) throws Exception {
        volunteer(1, Tier.HELPER, 1);
        Raised incident = raise("{\"location\":{\"latitude\":21.0,\"longitude\":84.4},\"reporterPhone\":\"0000000077\"}");
        String offerToken = acceptWaiting(incident.id());
        call("GET", "/api/reporter/" + incident.reporterToken() + "/no-such-page", null);
        call("DELETE", "/api/reporter/" + incident.reporterToken(), null);
        call("GET", "/api/volunteer/" + offerToken + "/accept", null);

        for (String secret : List.of(incident.reporterToken(), incident.ambulanceToken(), offerToken,
                "0000000077", "0000000001")) {
            assertFalse(output.getAll().contains(secret));
        }
    }

    // ---- Answers ----

    @Test
    void answersCountAsWorseByTheRules_andSeenOnlyAfterTheConsoleShowedThem() throws Exception {
        Raised incident = raise();
        reporterAnswers(incident, "REACTS", "YES");
        reporterAnswers(incident, "BREATHING", "NOT_SURE");
        reporterAnswers(incident, "BLEEDING", "YES");
        reporterAnswers(incident, "TRAPPED", "NO");

        JsonNode detail = detail(incident.id());
        List<Boolean> worse = new ArrayList<>();
        detail.get("currentAnswers").forEach(a -> worse.add(a.get("worse").asBoolean()));
        assertEquals(List.of(false, true, true, false), worse);
        assertTrue(detail.at("/summary/breathingAlert").asBoolean());
        assertTrue(detail.get("spineInjuryAssumed").asBoolean());
        // Loading the page on the console is not enough; the console must report it.
        assertFalse(reporter(incident).at("/answers/0/seenByDispatcher").asBoolean());

        long first = detail.at("/answers/0/id").asLong();
        ok(dispatcherPost(incident.id(), "seen", "{\"answerIds\":[" + first + "],\"victimWorse\":false}"));
        assertTrue(reporter(incident).at("/answers/0/seenByDispatcher").asBoolean());
        assertFalse(reporter(incident).at("/answers/1/seenByDispatcher").asBoolean());

        // Another incident's console view cannot mark these answers.
        Raised other = raise();
        long second = detail.at("/answers/1/id").asLong();
        ok(dispatcherPost(other.id(), "seen", "{\"answerIds\":[" + second + "],\"victimWorse\":false}"));
        assertFalse(reporter(incident).at("/answers/1/seenByDispatcher").asBoolean());
    }

    @Test
    void volunteersNewestAnswerCountsMoreThanTheReporters() throws Exception {
        volunteer(1, Tier.HELPER, 1);
        Raised incident = raise();
        reporterAnswers(incident, "BREATHING", "NO");
        String token = acceptWaiting(incident.id());
        ok(volunteerPost(token, "answers", answer("BREATHING", "NO")));
        ok(volunteerPost(token, "answers", answer("BREATHING", "YES")));
        reporterAnswers(incident, "BREATHING", "NO");

        JsonNode detail = detail(incident.id());
        assertEquals(4, detail.get("answers").size());
        assertEquals(1, detail.get("currentAnswers").size());
        assertEquals("VOLUNTEER", detail.at("/currentAnswers/0/source").asText());
        assertEquals("YES", detail.at("/currentAnswers/0/value").asText());
        assertFalse(detail.at("/summary/breathingAlert").asBoolean());
        assertEquals("NO", reporter(incident).at("/answers/0/value").asText());

        // The dispatcher is told about the reporter's later, worse answer until the volunteer answers again.
        assertTrue(detail.at("/summary/reporterWorseAlert").asBoolean());
        ok(volunteerPost(token, "answers", answer("BREATHING", "YES")));
        assertFalse(detail(incident.id()).at("/summary/reporterWorseAlert").asBoolean());
    }

    @Test
    void victimIsWorse_alertsTheDispatcherUntilSeen() throws Exception {
        volunteer(1, Tier.HELPER, 1);
        Raised incident = raise();
        String token = acceptWaiting(incident.id());

        JsonNode page = ok(volunteerPost(token, "worse", null));
        assertTrue(page.get("victimWorseReported").asBoolean());
        assertFalse(page.get("victimWorseSeen").asBoolean());
        assertTrue(detail(incident.id()).at("/summary/victimWorseAlert").asBoolean());

        ok(dispatcherPost(incident.id(), "seen", "{\"answerIds\":[],\"victimWorse\":true}"));
        assertTrue(volunteerPage(token).get("victimWorseSeen").asBoolean());
        assertFalse(detail(incident.id()).at("/summary/victimWorseAlert").asBoolean());
        assertFalse(detail(incident.id()).get("victimWorseAt").isNull());

        clock.advance(Duration.ofSeconds(1));
        ok(volunteerPost(token, "worse", null));
        assertTrue(detail(incident.id()).at("/summary/victimWorseAlert").asBoolean());

        // A tap on "I have seen this" that was meant for an earlier report does not hide this one.
        String seen = "{\"answerIds\":[],\"victimWorse\":true,\"victimWorseAt\":\"%s\"}";
        ok(dispatcherPost(incident.id(), "seen", seen.formatted(TestWorld.TestClock.START)));
        assertTrue(detail(incident.id()).at("/summary/victimWorseAlert").asBoolean());
        ok(dispatcherPost(incident.id(), "seen", seen.formatted(detail(incident.id()).get("victimWorseAt").asText())));
        assertFalse(detail(incident.id()).at("/summary/victimWorseAlert").asBoolean());
    }

    // ---- Meet ----

    @Test
    void eachBlockerAppearsAndDisappears() throws Exception {
        volunteer(1, Tier.TRANSPORTER, 1);
        Raised incident = raise();
        assertEquals(List.of("NO_VOLUNTEER", "TRAPPED_NOT_ANSWERED"), blockers(incident.id()));

        String token = acceptWaiting(incident.id());
        assertEquals(List.of("VOLUNTEER_NOT_ARRIVED", "TRAPPED_NOT_ANSWERED"), blockers(incident.id()));

        ok(volunteerPost(token, "arrived", null));
        assertEquals(List.of("TRAPPED_NOT_ANSWERED"), blockers(incident.id()));

        ok(volunteerPost(token, "answers", answer("TRAPPED", "NOT_SURE")));
        assertEquals(List.of("TRAPPED"), blockers(incident.id()));

        ok(volunteerPost(token, "answers", answer("TRAPPED", "NO")));
        assertEquals(List.of(), blockers(incident.id()));

        TestWorld.meetingPointExists = false;
        assertEquals(List.of("NO_MEETING_POINT"), blockers(incident.id()));
        assertRefused(409, "MEET_BLOCKED", dispatcherPost(incident.id(), "instructions", CONFIRMED_MEET));
        TestWorld.meetingPointExists = true;

        ok(dispatcherPost(incident.id(), "complete", null));
        assertEquals(List.of("INCIDENT_CLOSED"), blockers(incident.id()));
        assertRefused(409, "INCIDENT_CLOSED", dispatcherPost(incident.id(), "instructions", CONFIRMED_MEET));
    }

    @Test
    void meetIsRefusedIfAnotherDispatcherHasSentSomethingMeanwhile() throws Exception {
        volunteer(1, Tier.TRANSPORTER, 1);
        Raised incident = raise();
        readyForMeet(incident);
        String meet = CONFIRMED_MEET.replace("}", ",\"noticeId\":%d}");
        long seen = detail(incident.id()).at("/notices/0/id").asLong();
        ok(dispatcherPost(incident.id(), "instructions", "{\"instruction\":\"STAY\"}"));

        assertRefused(409, "NOTICE_OUTDATED", dispatcherPost(incident.id(), "instructions", meet.formatted(seen)));
        assertEquals("STAY", detail(incident.id()).at("/summary/instruction").asText());
        long newest = detail(incident.id()).at("/notices/0/id").asLong();
        ok(dispatcherPost(incident.id(), "instructions", meet.formatted(newest)));
    }

    @Test
    void ifMeetIsNoLongerAllowedAfterItWasSent_theDispatcherIsAlertedAndDecides() throws Exception {
        Volunteer driver = volunteer(1, Tier.TRANSPORTER, 1);
        Raised incident = raise();
        String token = readyForMeet(incident);
        ok(dispatcherPost(incident.id(), "instructions", CONFIRMED_MEET));
        assertFalse(detail(incident.id()).at("/summary/meetProblemAlert").asBoolean());

        ok(volunteerPost(token, "answers", answer("TRAPPED", "YES")));
        assertTrue(detail(incident.id()).at("/summary/meetProblemAlert").asBoolean());
        assertEquals("MEET", detail(incident.id()).at("/summary/instruction").asText());

        ok(volunteerPost(token, "answers", answer("TRAPPED", "NO")));
        assertFalse(detail(incident.id()).at("/summary/meetProblemAlert").asBoolean());
        jdbc.update("UPDATE volunteers SET verified = FALSE WHERE id = ?", driver.getId());
        assertEquals(List.of("NOT_VERIFIED"), blockers(incident.id()));
        assertTrue(detail(incident.id()).at("/summary/meetProblemAlert").asBoolean());

        ok(dispatcherPost(incident.id(), "instructions", "{\"instruction\":\"STAY\"}"));
        assertFalse(detail(incident.id()).at("/summary/meetProblemAlert").asBoolean());
        assertRefused(409, "MEET_BLOCKED", dispatcherPost(incident.id(), "instructions", CONFIRMED_MEET));
    }

    /** "I can help" works before the place is known, so "arrived" may be about somewhere else. */
    @Test
    void firstLocationAfterTheVolunteerArrived_meansTheyMustArriveAgain() throws Exception {
        volunteer(1, Tier.TRANSPORTER, 1);
        Raised incident = raise("{}");
        String path = "/api/reporter/" + incident.reporterToken();
        assertEquals(202, call("POST", path + "/help", "{\"phoneNumber\":\"0000000001\"}").status());
        String token = readyForMeet(incident);
        clock.advance(Duration.ofSeconds(1));
        ok(call("PUT", path + "/location", "{\"latitude\":21.0,\"longitude\":84.4}"));

        assertEquals("notice.locationChanged", volunteerPage(token).at("/notice/messageKey").asText());
        assertEquals(List.of("VOLUNTEER_NOT_ARRIVED"), blockers(incident.id()));
        ok(volunteerPost(token, "arrived", null));
        assertEquals(List.of("TRAPPED_NOT_ANSWERED"), blockers(incident.id()));
    }

    @Test
    void meetIsRefusedForAVolunteerWhoIsNotATransporter() throws Exception {
        volunteer(1, Tier.FIRST_AIDER, 1);
        Raised incident = raise();
        readyForMeet(incident);
        // Nobody can drive, so no driver has checked whether the victim is trapped either.
        assertEquals(List.of("NOT_TRANSPORTER", "TRAPPED_NOT_ANSWERED"), blockers(incident.id()));
        assertRefused(409, "MEET_BLOCKED", dispatcherPost(incident.id(), "instructions", CONFIRMED_MEET));
        assertEquals("STAY", detail(incident.id()).at("/summary/instruction").asText());
    }

    @Test
    void meetNeedsBothConfirmations() throws Exception {
        volunteer(1, Tier.TRANSPORTER, 1);
        Raised incident = raise();
        readyForMeet(incident);
        for (String body : List.of("{\"instruction\":\"MEET\"}",
                "{\"instruction\":\"MEET\",\"confirmed\":true}",
                "{\"instruction\":\"MEET\",\"answersConfirmedByVoice\":true}")) {
            assertRefused(400, "CONFIRMATION_REQUIRED", dispatcherPost(incident.id(), "instructions", body));
        }
        assertEquals("STAY", detail(incident.id()).at("/summary/instruction").asText());
    }

    @Test
    void meetReachesEveryone_andTheAppNeverSendsItByItself() throws Exception {
        volunteer(1, Tier.TRANSPORTER, 1);
        Raised incident = raise();
        String token = readyForMeet(incident);
        // Everything is ready, but nobody has decided: still Stay.
        triggers.checkOffers();
        assertEquals("STAY", detail(incident.id()).at("/summary/instruction").asText());
        assertTrue(volunteerPage(token).get("routeToMeetingPoint").isEmpty());

        ok(dispatcherPost(incident.id(), "instructions", CONFIRMED_MEET));

        JsonNode volunteer = volunteerPage(token);
        assertEquals("notice.meet", volunteer.at("/notice/messageKey").asText());
        assertEquals("node-7", volunteer.at("/notice/meetingPoint/nodeId").asText());
        assertEquals(2, volunteer.get("routeToMeetingPoint").size());
        assertEquals("MEET", reporter(incident).at("/notice/instruction").asText());
        JsonNode ambulance = ok(call("GET", "/api/ambulance/" + incident.ambulanceToken(), null));
        assertEquals(21.1, ambulance.at("/destination/latitude").asDouble());
        assertEquals(21.0, ambulance.at("/incidentLocation/latitude").asDouble());

        // A trapped answer that turns worse after Meet changes nothing by itself; the console shows it.
        ok(volunteerPost(token, "answers", answer("TRAPPED", "YES")));
        assertEquals("MEET", detail(incident.id()).at("/summary/instruction").asText());
        assertEquals(List.of("TRAPPED"), blockers(incident.id()));
    }

    @Test
    void optionsNeedALocation_andUseTheVolunteerBeingAsked() throws Exception {
        Raised nowhere = raise("{}");
        assertRefused(409, "NO_LOCATION", call("GET", "/api/dispatcher/incidents/" + nowhere.id() + "/options", null));
        assertTrue(blockers(nowhere.id()).contains("NO_MEETING_POINT"));

        Raised incident = raise();
        JsonNode options = ok(call("GET", "/api/dispatcher/incidents/" + incident.id() + "/options", null));
        assertEquals(25, options.at("/comparison/waitOption/paramedicContactMinutes").asInt());
        assertEquals("NO_VOLUNTEER", options.at("/meetBlockers/0").asText());
    }

    // ---- Notices ----

    @Test
    void acknowledgingAndOverdue() throws Exception {
        volunteer(1, Tier.TRANSPORTER, 1);
        Raised incident = raise();
        long stay = reporter(incident).at("/notice/id").asLong();
        assertFalse(isParty(incident.id(), "VOLUNTEER"));

        clock.advance(Duration.ofSeconds(20));
        String token = acceptWaiting(incident.id());
        assertTrue(isParty(incident.id(), "VOLUNTEER"));

        // The volunteer's 30 seconds start when accepting, not when the notice was made.
        clock.advance(Duration.ofSeconds(30));
        assertFalse(overdue(incident.id(), "VOLUNTEER"));
        clock.advance(Duration.ofSeconds(1));
        assertTrue(overdue(incident.id(), "VOLUNTEER"));
        assertTrue(detail(incident.id()).at("/summary/unacknowledgedAlert").asBoolean());
        // The first notice is never late for the others.
        assertFalse(overdue(incident.id(), "REPORTER"));
        assertFalse(overdue(incident.id(), "AMBULANCE"));

        String ackStay = "{\"noticeId\":" + stay + "}";
        assertTrue(ok(volunteerPost(token, "acks", ackStay)).at("/notice/acknowledged").asBoolean());
        ok(volunteerPost(token, "acks", ackStay)); // tapping twice is harmless
        assertFalse(detail(incident.id()).at("/summary/unacknowledgedAlert").asBoolean());

        // A new notice asks everyone again, and the old one can no longer be acknowledged.
        ok(volunteerPost(token, "arrived", null));
        ok(volunteerPost(token, "answers", answer("TRAPPED", "NO")));
        ok(dispatcherPost(incident.id(), "instructions", CONFIRMED_MEET));
        assertFalse(volunteerPage(token).at("/notice/acknowledged").asBoolean());
        assertRefused(409, "NOTICE_OUTDATED", volunteerPost(token, "acks", ackStay));
        long meet = reporter(incident).at("/notice/id").asLong();
        String ackMeet = "{\"noticeId\":" + meet + "}";
        ok(call("POST", "/api/reporter/" + incident.reporterToken() + "/acks", ackMeet));
        clock.advance(Duration.ofSeconds(31));
        assertFalse(overdue(incident.id(), "REPORTER"));
        assertTrue(overdue(incident.id(), "VOLUNTEER"));
        assertTrue(overdue(incident.id(), "AMBULANCE"));
        ok(call("POST", "/api/ambulance/" + incident.ambulanceToken() + "/acks", ackMeet));
        ok(volunteerPost(token, "acks", ackMeet));
        assertFalse(detail(incident.id()).at("/summary/unacknowledgedAlert").asBoolean());
    }

    @Test
    void changedLocationGoesBackToStay() throws Exception {
        volunteer(1, Tier.TRANSPORTER, 1);
        Raised incident = raise();
        String token = readyForMeet(incident);
        ok(dispatcherPost(incident.id(), "instructions", CONFIRMED_MEET));

        String place = "{\"latitude\":21.0,\"longitude\":84.75}";
        ok(call("PUT", "/api/dispatcher/incidents/" + incident.id() + "/location", place));

        JsonNode notice = volunteerPage(token).get("notice");
        assertEquals("STAY", notice.get("instruction").asText());
        assertEquals("INCIDENT_CHANGED", notice.get("kind").asText());
        assertEquals("notice.locationChanged", notice.get("messageKey").asText());
        assertTrue(notice.get("meetingPoint").isNull());
        // The other base is nearer to the new place.
        assertEquals("far", detail(incident.id()).at("/ambulanceBase/id").asText());
        // The volunteer is not at the new place yet, and must check the victim again there.
        assertEquals(List.of("VOLUNTEER_NOT_ARRIVED"), blockers(incident.id()));
        clock.advance(Duration.ofSeconds(1));
        ok(volunteerPost(token, "arrived", null));
        assertEquals(List.of("TRAPPED_NOT_ANSWERED"), blockers(incident.id()));
        assertRefused(409, "MEET_BLOCKED", dispatcherPost(incident.id(), "instructions", CONFIRMED_MEET));
        ok(volunteerPost(token, "answers", answer("TRAPPED", "NO")));
        assertEquals(List.of(), blockers(incident.id()));

        int notices = detail(incident.id()).get("notices").size();
        ok(call("PUT", "/api/reporter/" + incident.reporterToken() + "/location", place));
        assertEquals(notices, detail(incident.id()).get("notices").size(), "The same place again is not a change");
    }

    @Test
    void volunteerCancelling_resetsToStay_andTheSearchGoesOn() throws Exception {
        Volunteer first = volunteer(1, Tier.TRANSPORTER, 1);
        Volunteer second = volunteer(2, Tier.HELPER, 2);
        Raised incident = raise();
        String token = readyForMeet(incident);
        ok(dispatcherPost(incident.id(), "instructions", CONFIRMED_MEET));

        assertEquals("CANCELLED", ok(volunteerPost(token, "cancel", "{\"reason\":\"Demo\"}")).get("status").asText());

        JsonNode detail = detail(incident.id());
        assertEquals("STAY", detail.at("/summary/instruction").asText());
        assertEquals("notice.volunteerChanged", detail.at("/notices/0/messageKey").asText());
        assertEquals("SEARCHING", detail.at("/summary/volunteer").asText());
        assertEquals(second.getId(), askedVolunteer(incident.id()));
        assertEquals(VolunteerStatus.AVAILABLE, statusOf(first));

        // The one who cancelled is not asked again, even on a retry.
        ok(volunteerPost(waitingOffer(incident.id()).getToken(), "reject", null));
        triggers.checkOffers();
        assertFalse(hasWaitingOffer(incident.id()));
        assertRefused(409, "OFFER_CLOSED", volunteerPost(token, "arrived", null));
    }

    @Test
    void nothingChangesAfterTheIncidentIsClosed() throws Exception {
        Volunteer volunteer = volunteer(1, Tier.HELPER, 1);
        Raised incident = raise();
        String token = acceptWaiting(incident.id());
        JsonNode cancelled = ok(dispatcherPost(incident.id(), "cancel", "{\"reason\":\"Demo reason\"}"));
        assertEquals("CANCELLED", cancelled.at("/summary/status").asText());
        assertEquals("Demo reason", cancelled.get("cancelReason").asText());
        assertEquals("CANCELLED", cancelled.at("/notices/0/kind").asText());
        assertEquals(VolunteerStatus.AVAILABLE, statusOf(volunteer));

        String reporterPath = "/api/reporter/" + incident.reporterToken();
        assertRefused(409, "INCIDENT_CLOSED", call("POST", reporterPath + "/answers", answer("REACTS", "YES")));
        assertRefused(409, "INCIDENT_CLOSED", call("PUT", reporterPath + "/location",
                "{\"latitude\":21.1,\"longitude\":84.4}"));
        assertRefused(409, "INCIDENT_CLOSED", dispatcherPost(incident.id(), "complete", null));
        assertRefused(409, "INCIDENT_CLOSED", dispatcherPost(incident.id(), "cancel", "{}"));
        for (String action : List.of("accept", "reject", "arrived", "worse", "complete")) {
            assertRefused(409, "INCIDENT_CLOSED", volunteerPost(token, action, null));
        }
        // The cancellation itself still has to be acknowledged, and the language switch keeps working.
        long notice = reporter(incident).at("/notice/id").asLong();
        assertTrue(ok(call("POST", reporterPath + "/acks", "{\"noticeId\":" + notice + "}"))
                .at("/notice/acknowledged").asBoolean());
        assertEquals("HI", ok(call("PUT", reporterPath + "/language", "{\"language\":\"HI\"}"))
                .get("language").asText());
    }

    // ---- "I can help" ----

    @Test
    void iCanHelp_alwaysAnswers202_andNeverShowsWhetherTheNumberIsRegistered() throws Exception {
        volunteers.save(newVolunteer(1, Tier.HELPER, 5).verified(false).build());
        volunteers.save(newVolunteer(2, Tier.HELPER, 5).status(VolunteerStatus.INACTIVE).build());
        Raised incident = raise();
        String path = "/api/reporter/" + incident.reporterToken() + "/help";
        JsonNode before = reporter(incident);

        for (String number : List.of("0000000001", "0000000002", "0000000099")) {
            Reply reply = call("POST", path, "{\"phoneNumber\":\"" + number + "\"}");
            assertEquals(202, reply.status());
            assertTrue(reply.body().isEmpty());
            assertTrue(offers.findByRequestId(incident.id()).isEmpty());
        }

        // Registered after the search had ended, straight in the database, so nobody has been asked yet.
        volunteer(3, Tier.HELPER, 5);
        Reply reply = call("POST", path, "{\"phoneNumber\":\"0000000003\"}");
        assertEquals(202, reply.status());
        assertTrue(reply.body().isEmpty());
        assertTrue(waitingOffer(incident.id()).isSelfRequested());
        assertEquals(before, reporter(incident));

        ok(dispatcherPost(incident.id(), "cancel", "{}"));
        assertEquals(202, call("POST", path, "{\"phoneNumber\":\"0000000003\"}").status());
    }

    @Test
    void iCanHelp_replacesTheWaitingOffer_butNotAnAcceptedOne() throws Exception {
        Volunteer near = volunteer(1, Tier.HELPER, 1);
        Volunteer atTheScene = volunteer(2, Tier.TRANSPORTER, 60);
        Raised incident = raise();
        String path = "/api/reporter/" + incident.reporterToken() + "/help";
        String firstToken = waitingOffer(incident.id()).getToken();
        assertEquals(near.getId(), askedVolunteer(incident.id()));

        assertEquals(202, call("POST", path, "{\"phoneNumber\":\"0000000002\"}").status());
        assertEquals(AssignmentStatus.CANCELLED, offerStatus(firstToken));
        assertRefused(409, "OFFER_CLOSED", volunteerPost(firstToken, "accept", null));
        assertEquals(atTheScene.getId(), askedVolunteer(incident.id()));

        // If the helper does not answer, the volunteer who was pushed aside gets another chance.
        clock.advance(Duration.ofSeconds(30));
        triggers.checkOffers();
        assertEquals(near.getId(), askedVolunteer(incident.id()));

        String token = acceptWaiting(incident.id());
        assertRefused(409, "OFFER_TAKEN", volunteerPost(firstToken, "accept", null));
        assertEquals(202, call("POST", path, "{\"phoneNumber\":\"0000000002\"}").status());
        assertEquals(AssignmentStatus.ACCEPTED, offerStatus(token));
        assertFalse(hasWaitingOffer(incident.id()));
    }

    @Test
    void iCanHelp_worksOncePerVolunteer_soTappingAgainCannotFloodThemOrBlockOthers() throws Exception {
        volunteer(1, Tier.HELPER, 1);
        Volunteer other = volunteer(2, Tier.HELPER, 2);
        Raised incident = raise("{}");
        String path = "/api/reporter/" + incident.reporterToken();
        for (int tap = 0; tap < 5; tap++) {
            assertEquals(202, call("POST", path + "/help", "{\"phoneNumber\":\"0000000001\"}").status());
        }
        assertEquals(1, offers.findByRequestId(incident.id()).size());

        ok(call("PUT", path + "/location", "{\"latitude\":21.0,\"longitude\":84.4}"));
        ok(volunteerPost(waitingOffer(incident.id()).getToken(), "reject", null));
        assertEquals(other.getId(), askedVolunteer(incident.id()));
        assertEquals(202, call("POST", path + "/help", "{\"phoneNumber\":\"0000000001\"}").status());
        assertEquals(other.getId(), askedVolunteer(incident.id()));
    }

    // ---- Simulated messages ----

    @Test
    void simulatedMessages_reporterLink_offer_andSomethingChanged() throws Exception {
        volunteer(1, Tier.TRANSPORTER, 1);
        JsonNode created = ok(call("POST", "/api/dispatcher/incidents",
                "{\"location\":{\"latitude\":21.0,\"longitude\":84.4},\"reporterPhone\":\"0000000077\"}"), 201);
        assertEquals("DISPATCHER", created.at("/summary/source").asText());
        assertEquals("SEARCHING", created.at("/summary/volunteer").asText());
        long id = created.at("/summary/id").asLong();

        JsonNode outbox = ok(call("GET", "/api/dispatcher/sms", null));
        assertEquals(2, outbox.size());
        JsonNode offer = outbox.get(0);
        JsonNode link = outbox.get(1);
        assertEquals("REPORTER", link.get("party").asText());
        assertEquals("0000000077", link.get("phoneNumber").asText());
        assertEquals(created.get("reporterLinkPath").asText(), link.get("linkPath").asText());
        assertEquals("VOLUNTEER", offer.get("party").asText());
        assertEquals("/v/" + waitingOffer(id).getToken(), offer.get("linkPath").asText());

        acceptWaiting(id);
        ok(dispatcherPost(id, "instructions", "{\"instruction\":\"STAY\"}"));
        ok(dispatcherPost(id, "cancel", "{}"));
        outbox = ok(call("GET", "/api/dispatcher/sms", null));
        assertEquals(4, outbox.size());
        for (JsonNode sms : outbox) {
            String body = sms.get("body").asText();
            assertTrue(body.startsWith("DEMO MESSAGE"));
            assertTrue(body.endsWith("http://localhost:8080" + sms.get("linkPath").asText()));
            assertEquals("OUTBOUND", sms.get("direction").asText());
            assertFalse(body.contains("21.0"), "A message must not contain the place");
        }
    }

    @Test
    void webReportSendsNoReporterMessage_andTheListIsNewestFirst() throws Exception {
        Raised one = raise("{\"reporterPhone\":\"0000000077\"}");
        Raised two = raise();
        assertEquals(0, ok(call("GET", "/api/dispatcher/sms", null)).size());
        JsonNode list = ok(call("GET", "/api/dispatcher/incidents", null));
        assertEquals(two.id(), list.at("/0/id").asLong());
        assertEquals(one.id(), list.at("/1/id").asLong());
    }
}
