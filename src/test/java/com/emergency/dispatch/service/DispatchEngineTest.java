package com.emergency.dispatch.service;

import com.emergency.dispatch.entity.Assignment;
import com.emergency.dispatch.entity.Volunteer;
import com.emergency.dispatch.entity.enums.AssignmentStatus;
import com.emergency.dispatch.entity.enums.RequestStatus;
import com.emergency.dispatch.entity.enums.Speciality;
import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.entity.enums.VolunteerStatus;
import com.emergency.dispatch.exception.BusinessException;
import com.emergency.dispatch.support.IncidentTestBase;
import com.emergency.dispatch.support.TestWorld;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Milestone M2: who is asked, in what order, and what happens to each offer. */
class DispatchEngineTest extends IncidentTestBase {

    @Autowired private DispatchService dispatchService;

    private RequestStatus incidentStatus(Long id) {
        return incidents.findById(id).orElseThrow().getStatus();
    }

    // ---- Who is asked first ----

    @Test
    void transporterWhoBeatsTheAmbulanceIsAskedFirst_thenEveryoneByDrivingTime() throws Exception {
        // The ambulance needs about 25 minutes; a volunteer needs 2 minutes plus 1 per km.
        Volunteer slowTransporter = volunteer(1, Tier.TRANSPORTER, 30);
        Volunteer helper = volunteer(2, Tier.HELPER, 1);
        Volunteer fastTransporter = volunteer(3, Tier.TRANSPORTER, 15);
        Volunteer fasterTransporter = volunteer(4, Tier.TRANSPORTER, 10);
        Volunteer firstAider = volunteer(5, Tier.FIRST_AIDER, 5);

        Long incident = raise().id();
        List<Long> asked = new ArrayList<>();
        while (hasWaitingOffer(incident)) {
            asked.add(askedVolunteer(incident));
            ok(volunteerPost(waitingOffer(incident).getToken(), "reject", null));
        }

        assertEquals(List.of(fasterTransporter.getId(), fastTransporter.getId(),
                helper.getId(), firstAider.getId(), slowTransporter.getId()), asked);
        assertEquals(RequestStatus.UNASSIGNED, incidentStatus(incident));
    }

    @Test
    void transporterWhoArrivesTogetherWithTheAmbulanceGetsNoPriority() throws Exception {
        // 24 km + 2 minutes is later than the ambulance's 22.2 km + 3 minutes.
        volunteer(1, Tier.TRANSPORTER, 24);
        Volunteer helper = volunteer(2, Tier.HELPER, 23);
        assertEquals(helper.getId(), askedVolunteer(raise().id()));
    }

    @Test
    void volunteerWithoutAKnownRoadIsAskedLast() throws Exception {
        volunteers.save(newVolunteer(1, Tier.TRANSPORTER, 0).latitude(TestWorld.NO_ROAD_LATITUDE).build());
        Volunteer reachable = volunteer(2, Tier.HELPER, 60);
        assertEquals(reachable.getId(), askedVolunteer(raise().id()));
    }

    @Test
    void drivingTimeDecides_notDistance() throws Exception {
        Volunteer nearOnABadRoad = volunteer(1, Tier.HELPER, 1);
        Volunteer farther = volunteer(2, Tier.HELPER, 5);
        TestWorld.BAD_ROAD_LATITUDES.add(nearOnABadRoad.getLatitude());
        TestWorld.BAD_ROAD_LATITUDES.add(TestWorld.NEAR_BASE.location().latitude());

        Long incident = raise().id();
        assertEquals(farther.getId(), askedVolunteer(incident));
        assertEquals("far", detail(incident).at("/ambulanceBase/id").asText());
    }

    @Test
    void volunteerWhoIsNoLongerVerifiedOrFreeCannotAccept() throws Exception {
        volunteer(1, Tier.HELPER, 1);
        Long incident = raise().id();
        String token = waitingOffer(incident).getToken();
        jdbc.update("UPDATE volunteers SET verified = FALSE");
        assertRefused(409, "OFFER_CLOSED", volunteerPost(token, "accept", null));
        jdbc.update("UPDATE volunteers SET verified = TRUE, status = 'INACTIVE'");
        assertRefused(409, "OFFER_CLOSED", volunteerPost(token, "accept", null));
        jdbc.update("UPDATE volunteers SET status = 'AVAILABLE'");
        ok(volunteerPost(token, "accept", null));
    }

    @Test
    void anEditFormOpenedWhileTheVolunteerWasHelpingDoesNotKeepThemBusy() throws Exception {
        Volunteer volunteer = volunteer(1, Tier.HELPER, 1);
        Long incident = raise().id();
        acceptWaiting(incident);
        ok(dispatcherPost(incident, "complete", null));
        ok(call("PUT", "/api/volunteers/" + volunteer.getId(), """
                {"name":"Demo Volunteer 1","phoneNumber":"0000000001","status":"BUSY","hubId":%d,
                 "specialities":["GENERAL_SUPPORT"],"tier":"HELPER","verified":true,
                 "latitude":21.0,"longitude":84.4}""".formatted(hub.getId())));
        assertEquals(VolunteerStatus.AVAILABLE, statusOf(volunteer));
    }

    @Test
    void unverifiedUnavailableOrUnplacedVolunteersAreNeverAsked() throws Exception {
        volunteers.save(newVolunteer(1, Tier.TRANSPORTER, 1).verified(false).build());
        volunteers.save(newVolunteer(2, Tier.TRANSPORTER, 1).status(VolunteerStatus.BUSY).build());
        volunteers.save(newVolunteer(3, Tier.TRANSPORTER, 1).status(VolunteerStatus.INACTIVE).build());
        volunteers.save(newVolunteer(4, Tier.TRANSPORTER, 1).latitude(null).longitude(null).build());

        Long incident = raise().id();
        triggers.checkOffers();

        assertTrue(offers.findByRequestId(incident).isEmpty());
        assertEquals(RequestStatus.UNASSIGNED, incidentStatus(incident));
    }

    @Test
    void searchStartsOnlyWhenTheLocationIsKnown() throws Exception {
        volunteer(1, Tier.HELPER, 1);
        Raised incident = raise("{}");
        assertFalse(hasWaitingOffer(incident.id()));
        assertEquals("WAITING_FOR_LOCATION", detail(incident.id()).at("/summary/volunteer").asText());

        ok(call("PUT", "/api/reporter/" + incident.reporterToken() + "/location",
                "{\"latitude\":21.0,\"longitude\":84.4}"));
        assertTrue(hasWaitingOffer(incident.id()));
        assertEquals("near", detail(incident.id()).at("/ambulanceBase/id").asText());
        // A first location is not a change, so there is still only the first notice.
        assertEquals(1, detail(incident.id()).get("notices").size());
    }

    // ---- Nobody available ----

    @Test
    void nobodyAvailable_reporterIsTold_andTheAmbulanceStillComes() throws Exception {
        Raised incident = raise();
        assertEquals("UNASSIGNED", detail(incident.id()).at("/summary/status").asText());
        assertEquals("NONE_FOUND",
                ok(call("GET", "/api/reporter/" + incident.reporterToken(), null)).get("volunteer").asText());

        var ambulance = ok(call("GET", "/api/ambulance/" + incident.ambulanceToken(), null));
        assertEquals("near", ambulance.at("/base/id").asText());
        assertEquals(21.0, ambulance.at("/destination/latitude").asDouble());
        assertEquals(2, ambulance.get("route").size());
    }

    // ---- Expiry, reject and late accept ----

    @Test
    void expiredOfferPassesToTheNextVolunteer() throws Exception {
        Volunteer first = volunteer(1, Tier.HELPER, 1);
        Volunteer second = volunteer(2, Tier.HELPER, 2);
        Long incident = raise().id();
        String firstToken = waitingOffer(incident).getToken();
        assertEquals(first.getId(), askedVolunteer(incident));

        clock.advance(Duration.ofSeconds(29));
        triggers.checkOffers();
        assertEquals(AssignmentStatus.ASSIGNED, offerStatus(firstToken));

        clock.advance(Duration.ofSeconds(1));
        triggers.checkOffers();
        assertEquals(AssignmentStatus.EXPIRED, offerStatus(firstToken));
        assertEquals(second.getId(), askedVolunteer(incident));

        clock.advance(Duration.ofSeconds(30));
        triggers.checkOffers();
        assertEquals(RequestStatus.UNASSIGNED, incidentStatus(incident));
        // Nobody is asked a second time before the pause is over.
        triggers.checkOffers();
        assertEquals(2, offers.findByRequestId(incident).size());
    }

    @Test
    void rejectedOfferPassesToTheNextVolunteer() throws Exception {
        volunteer(1, Tier.HELPER, 1);
        Volunteer second = volunteer(2, Tier.HELPER, 2);
        Long incident = raise().id();
        String token = waitingOffer(incident).getToken();

        assertEquals("REJECTED", ok(volunteerPost(token, "reject", null)).get("status").asText());
        assertEquals(second.getId(), askedVolunteer(incident));
        assertRefused(409, "OFFER_CLOSED", volunteerPost(token, "accept", null));
        assertRefused(409, "OFFER_CLOSED", volunteerPost(token, "reject", null));
    }

    @Test
    void lateAcceptIsRefused_evenIfTheJobHasNotRun() throws Exception {
        volunteer(1, Tier.HELPER, 1);
        Long incident = raise().id();
        String token = waitingOffer(incident).getToken();
        clock.advance(Duration.ofSeconds(30));

        assertRefused(409, "OFFER_EXPIRED", volunteerPost(token, "accept", null));
        triggers.checkOffers();
        assertRefused(409, "OFFER_EXPIRED", volunteerPost(token, "accept", null));
        assertNotEquals(RequestStatus.ASSIGNED, incidentStatus(incident));
    }

    @Test
    void acceptJustInTimeWorks() throws Exception {
        Volunteer volunteer = volunteer(1, Tier.HELPER, 1);
        Long incident = raise().id();
        clock.advance(Duration.ofMillis(29_999));
        String token = acceptWaiting(incident);

        assertEquals(RequestStatus.ASSIGNED, incidentStatus(incident));
        assertEquals(VolunteerStatus.BUSY, statusOf(volunteer));
        clock.advance(Duration.ofMinutes(5));
        triggers.checkOffers();
        assertEquals(AssignmentStatus.ACCEPTED, offerStatus(token));
    }

    // ---- Two things at the same moment, with real threads and the real database ----

    @Test
    void twoSimultaneousAcceptsOfOneOffer_exactlyOneSucceeds() throws Exception {
        for (int round = 0; round < 10; round++) {
            volunteer(100 + round, Tier.HELPER, 1);
            Long incident = raise().id();
            Long offerId = waitingOffer(incident).getId();

            assertOneWinner(atTheSameTime(() -> accept(offerId), () -> accept(offerId)), "OFFER_CLOSED");
            assertEquals(RequestStatus.ASSIGNED, incidentStatus(incident));
        }
    }

    @Test
    void twoVolunteersAcceptTheSameIncidentSimultaneously_exactlyOneSucceeds() throws Exception {
        for (int round = 0; round < 10; round++) {
            volunteer(200 + round, Tier.HELPER, 1);
            Long incident = raise().id();
            Long firstOffer = waitingOffer(incident).getId();
            // The app never makes two waiting offers for one incident, so add the second one by hand.
            Volunteer other = volunteer(300 + round, Tier.HELPER, 2);
            Long secondOffer = offers.save(Assignment.builder()
                    .request(incidents.findById(incident).orElseThrow()).volunteer(other)
                    .assignedAt(clock.instant()).expiresAt(clock.instant().plusSeconds(30)).build()).getId();

            assertOneWinner(atTheSameTime(() -> accept(firstOffer), () -> accept(secondOffer)), "OFFER_TAKEN");
            long accepted = offers.findByRequestId(incident).stream()
                    .filter(offer -> offer.getStatus() == AssignmentStatus.ACCEPTED).count();
            assertEquals(1, accepted);
            // Leave nobody free for the next round.
            jdbc.update("UPDATE volunteers SET status = 'INACTIVE'");
        }
    }

    @Test
    void twoIncidentsAtTheSameMomentNeverShareOneVolunteer() throws Exception {
        for (int round = 0; round < 10; round++) {
            Volunteer only = volunteer(400 + round, Tier.HELPER, 1);
            atTheSameTime(() -> raise().id().toString(), () -> raise().id().toString());

            long asked = offers.findAll().stream()
                    .filter(offer -> offer.getVolunteer().getId().equals(only.getId())).count();
            assertEquals(1, asked);
            jdbc.update("UPDATE volunteers SET status = 'INACTIVE'");
        }
    }

    /** @return "OK", or the error code */
    private String accept(Long offerId) {
        try {
            dispatchService.accept(offerId);
            return "OK";
        } catch (BusinessException ex) {
            assertEquals(409, ex.getStatus().value());
            return ex.getCode();
        }
    }

    private static void assertOneWinner(List<String> results, String loserCode) {
        assertEquals(1, Collections.frequency(results, "OK"), results.toString());
        assertEquals(1, Collections.frequency(results, loserCode), results.toString());
    }

    private static List<String> atTheSameTime(Callable<String> one, Callable<String> two) throws Exception {
        CyclicBarrier start = new CyclicBarrier(2);
        try (ExecutorService threads = Executors.newFixedThreadPool(2)) {
            List<Future<String>> futures = new ArrayList<>();
            for (Callable<String> action : List.of(one, two)) {
                futures.add(threads.submit(() -> {
                    start.await();
                    return action.call();
                }));
            }
            return List.of(futures.get(0).get(), futures.get(1).get());
        }
    }

    // ---- Trying again ----

    @Test
    void newVolunteerIsOfferedAnUnassignedIncident_oldestFirst() throws Exception {
        Long older = raise().id();
        clock.advance(Duration.ofSeconds(5));
        Long newer = raise().id();

        ok(call("POST", "/api/volunteers", """
                {"name":"Demo New","phoneNumber":"0000000009","hubId":%d,"specialities":["MEDICAL"],
                 "latitude":21.01,"longitude":84.4,"tier":"HELPER","verified":true}""".formatted(hub.getId())), 201);

        assertTrue(hasWaitingOffer(older));
        assertFalse(hasWaitingOffer(newer));
        assertEquals(RequestStatus.CREATED, incidentStatus(older));
        assertEquals(RequestStatus.UNASSIGNED, incidentStatus(newer));
    }

    @Test
    void volunteerVerifiedByAnAdminIsOfferedAnUnassignedIncident() throws Exception {
        Volunteer volunteer = volunteers.save(newVolunteer(1, Tier.HELPER, 1).verified(false).build());
        Long incident = raise().id();
        ok(call("PUT", "/api/volunteers/" + volunteer.getId(), """
                {"name":"Demo Volunteer 1","phoneNumber":"0000000001","hubId":%d,"specialities":["MEDICAL"],
                 "status":"AVAILABLE","latitude":21.01,"longitude":84.4,"verified":true}""".formatted(hub.getId())));
        assertEquals(volunteer.getId(), askedVolunteer(incident));
    }

    @Test
    void whenSomeoneElseBecomesFree_thoseWhoDidNotAnswerStillWait() throws Exception {
        Volunteer rejecting = volunteer(1, Tier.HELPER, 1);
        volunteer(2, Tier.HELPER, 2);
        Long incident = raise().id();
        ok(volunteerPost(waitingOffer(incident).getToken(), "reject", null));
        letOfferRunOut();
        assertEquals(RequestStatus.UNASSIGNED, incidentStatus(incident));

        triggers.onVolunteerAvailable(new DispatchService.VolunteerAvailable(rejecting.getId()));

        assertFalse(hasWaitingOffer(incident));
    }

    @Test
    void thoseWhoDidNotAnswerAreAskedAgainAfterTwoMinutes_andNotBefore() throws Exception {
        Volunteer first = volunteer(1, Tier.HELPER, 1);
        Volunteer second = volunteer(2, Tier.HELPER, 2);
        Long incident = raise().id();
        letOfferRunOut();
        letOfferRunOut();
        assertEquals(RequestStatus.UNASSIGNED, incidentStatus(incident));

        // The pause counts from the second offer, which closed last.
        clock.advance(Duration.ofSeconds(119));
        triggers.checkOffers();
        assertFalse(hasWaitingOffer(incident));

        clock.advance(Duration.ofSeconds(1));
        triggers.checkOffers();
        assertEquals(first.getId(), askedVolunteer(incident));
        assertEquals(RequestStatus.CREATED, incidentStatus(incident));

        // The next one in the same round does not wait again, and nobody gets two turns in one round.
        letOfferRunOut();
        assertEquals(second.getId(), askedVolunteer(incident));
        letOfferRunOut();
        assertFalse(hasWaitingOffer(incident));
        assertEquals(4, offers.findByRequestId(incident).size());
    }

    @Test
    void thoseWhoRejectedOrLeftAreNeverAskedAgain() throws Exception {
        volunteer(1, Tier.HELPER, 1);
        volunteer(2, Tier.HELPER, 2);
        Volunteer slow = volunteer(3, Tier.HELPER, 3);
        Long incident = raise().id();
        ok(volunteerPost(waitingOffer(incident).getToken(), "reject", null));
        ok(volunteerPost(acceptWaiting(incident), "cancel", "{}"));
        assertEquals(slow.getId(), askedVolunteer(incident));
        letOfferRunOut();

        List<Long> askedAgain = new ArrayList<>();
        for (int minute = 0; minute < 20; minute++) {
            clock.advance(Duration.ofMinutes(1));
            triggers.checkOffers();
            if (hasWaitingOffer(incident)) {
                askedAgain.add(askedVolunteer(incident));
                letOfferRunOut();
            }
        }
        assertEquals(List.of(slow.getId(), slow.getId()), askedAgain);
    }

    @Test
    void rejectingTheSecondTimeAlsoCounts() throws Exception {
        volunteer(1, Tier.HELPER, 1);
        Long incident = raise().id();
        letOfferRunOut();
        waitForTheNextRound();
        ok(volunteerPost(waitingOffer(incident).getToken(), "reject", null));
        waitForTheNextRound();
        assertFalse(hasWaitingOffer(incident));
    }

    @Test
    void nobodyIsAskedMoreThanThreeTimes() throws Exception {
        volunteer(1, Tier.HELPER, 1);
        Long incident = raise().id();
        for (int asks = 1; asks <= 3; asks++) {
            assertTrue(hasWaitingOffer(incident));
            assertEquals(asks, offers.findByRequestId(incident).size());
            letOfferRunOut();
            waitForTheNextRound();
        }
        clock.advance(Duration.ofHours(1));
        triggers.checkOffers();
        assertFalse(hasWaitingOffer(incident));
        assertEquals(3, offers.findByRequestId(incident).size());
        assertTrue(noVolunteerAlert(incident));
    }

    @Test
    void newVolunteerIsAskedDuringThePause_andTheOthersWaitForThatOfferToo() throws Exception {
        Volunteer slow = volunteer(1, Tier.HELPER, 1);
        Long incident = raise().id();
        letOfferRunOut();
        clock.advance(Duration.ofMinutes(1));

        Volunteer added = volunteer(2, Tier.HELPER, 5);
        triggers.checkOffers();
        assertEquals(added.getId(), askedVolunteer(incident));

        letOfferRunOut();
        clock.advance(Duration.ofSeconds(119));
        triggers.checkOffers();
        assertFalse(hasWaitingOffer(incident));
        clock.advance(Duration.ofSeconds(1));
        triggers.checkOffers();
        assertEquals(slow.getId(), askedVolunteer(incident));
    }

    @Test
    void aVolunteerWhoDidNotAnswerIsAskedStraightAwayWhenTheyBecomeFree() throws Exception {
        Volunteer volunteer = volunteer(1, Tier.HELPER, 1);
        Long first = raise().id();
        letOfferRunOut();
        Long second = raise().id();
        String token = acceptWaiting(second);

        ok(volunteerPost(token, "complete", null));

        assertEquals(volunteer.getId(), askedVolunteer(first));
    }

    @Test
    void nothingIsSentForAClosedIncident() throws Exception {
        volunteer(1, Tier.HELPER, 1);
        Long cancelled = raise().id();
        letOfferRunOut();
        ok(dispatcherPost(cancelled, "cancel", "{\"reason\":\"Test\"}"));
        int messages = jdbc.queryForObject("SELECT COUNT(*) FROM mock_sms", Integer.class);

        waitForTheNextRound();
        waitForTheNextRound();

        assertEquals(1, offers.findByRequestId(cancelled).size());
        assertEquals(messages, jdbc.queryForObject("SELECT COUNT(*) FROM mock_sms", Integer.class));
        assertFalse(noVolunteerAlert(cancelled));
    }

    // ---- The dispatcher's alert ----

    @Test
    void alertStartsWhenEveryoneWasAsked_staysWhileAskingAgain_andEndsWhenSomeoneAccepts() throws Exception {
        volunteer(1, Tier.HELPER, 1);
        volunteer(2, Tier.HELPER, 2);
        Long incident = raise().id();
        assertFalse(noVolunteerAlert(incident));
        letOfferRunOut();
        assertFalse(noVolunteerAlert(incident));
        letOfferRunOut();
        assertTrue(noVolunteerAlert(incident));
        assertTrue(ok(call("GET", "/api/dispatcher/incidents", null)).at("/0/noVolunteerAlert").asBoolean());

        waitForTheNextRound();
        assertTrue(hasWaitingOffer(incident));
        assertTrue(noVolunteerAlert(incident));

        String token = acceptWaiting(incident);
        assertFalse(noVolunteerAlert(incident));

        // The volunteer leaves, and everyone else was asked before.
        ok(volunteerPost(token, "cancel", "{}"));
        assertTrue(noVolunteerAlert(incident));
    }

    @Test
    void alertStartsAtOnceIfThereIsNobodyToAsk_butNotBeforeThePlaceIsKnown() throws Exception {
        assertTrue(noVolunteerAlert(raise().id()));
        assertFalse(noVolunteerAlert(raise("{}").id()));
    }

    private boolean noVolunteerAlert(Long incident) throws Exception {
        return detail(incident).at("/summary/noVolunteerAlert").asBoolean();
    }

    private void letOfferRunOut() {
        clock.advance(Duration.ofSeconds(30));
        triggers.checkOffers();
    }

    private void waitForTheNextRound() {
        clock.advance(Duration.ofMinutes(2));
        triggers.checkOffers();
    }

    @Test
    void editingAVolunteerWhoCannotBeAskedDoesNotAskOthersAgain() throws Exception {
        volunteer(1, Tier.HELPER, 1);
        Long incident = raise().id();
        clock.advance(Duration.ofSeconds(30));
        triggers.checkOffers();
        ok(call("POST", "/api/volunteers", """
                {"name":"Demo New","phoneNumber":"0000000009","hubId":%d,"specialities":["MEDICAL"],
                 "latitude":21.01,"longitude":84.4,"verified":false}""".formatted(hub.getId())), 201);
        assertFalse(hasWaitingOffer(incident));
        assertEquals(RequestStatus.UNASSIGNED, incidentStatus(incident));
    }

    @Test
    void finishingOneIncidentFreesTheVolunteerForAnother() throws Exception {
        Volunteer volunteer = volunteer(1, Tier.HELPER, 1);
        Long first = raise().id();
        String token = acceptWaiting(first);
        Long second = raise().id();
        assertEquals(RequestStatus.UNASSIGNED, incidentStatus(second));

        ok(volunteerPost(token, "complete", null));

        assertEquals(RequestStatus.COMPLETED, incidentStatus(first));
        assertEquals(volunteer.getId(), askedVolunteer(second));
    }

    @Test
    void volunteerFreedByRejectingIsAskedAboutAnotherIncidentByTheNextCheck() throws Exception {
        Volunteer only = volunteer(1, Tier.HELPER, 1);
        Long first = raise().id();
        Long second = raise().id();
        assertFalse(hasWaitingOffer(second));

        ok(volunteerPost(waitingOffer(first).getToken(), "reject", null));
        triggers.checkOffers();

        assertEquals(only.getId(), askedVolunteer(second));
    }

    // ---- The older endpoints use the same engine ----

    @Test
    void oldEndpointsShareTheEngine() throws Exception {
        // Speciality and hub no longer matter: this volunteer has neither the right one nor a near hub.
        volunteers.save(newVolunteer(1, Tier.HELPER, 1).specialities(new java.util.HashSet<>(List.of(Speciality.TECHNICAL)))
                .build());
        var created = ok(call("POST", "/api/requests",
                "{\"requestType\":\"MEDICAL\",\"urgency\":\"HIGH\",\"latitude\":21.0,\"longitude\":84.4}"), 201);
        Long incident = created.get("id").asLong();
        assertEquals("CREATED", created.get("status").asText());
        assertEquals("notice.stay", detail(incident).at("/notices/0/messageKey").asText());
        assertEquals("near", detail(incident).at("/ambulanceBase/id").asText());

        Long offer = waitingOffer(incident).getId();
        assertEquals(21.0, ok(call("PUT", "/api/assignments/" + offer + "/accept", null)).get("latitude").asDouble());
        assertEquals(409, call("PUT", "/api/assignments/" + offer + "/accept", null).status());
        assertEquals("COMPLETED", ok(call("PUT", "/api/requests/" + incident + "/complete", null)).get("status").asText());
        assertEquals(AssignmentStatus.COMPLETED, offers.findById(offer).orElseThrow().getStatus());
        assertNull(offers.findById(offer).orElseThrow().getArrivedAt());
    }

    @Test
    void lateAcceptThroughTheOldEndpointIsRefusedToo() throws Exception {
        volunteer(1, Tier.HELPER, 1);
        Long offer = waitingOffer(raise().id()).getId();
        clock.advance(Duration.ofSeconds(31));
        assertRefused(409, "OFFER_EXPIRED", call("PUT", "/api/assignments/" + offer + "/accept", null));
    }
}
