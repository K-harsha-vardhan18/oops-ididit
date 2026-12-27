package com.emergency.dispatch.service;

import com.emergency.dispatch.entity.Assignment;
import com.emergency.dispatch.entity.Volunteer;
import com.emergency.dispatch.entity.enums.AssignmentStatus;
import com.emergency.dispatch.entity.enums.RequestStatus;
import com.emergency.dispatch.entity.enums.SearchType;
import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.entity.enums.VolunteerStatus;
import com.emergency.dispatch.support.IncidentTestBase;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Two searches side by side, section 3 of CONTRACT-2.md. The ambulance needs about 25 minutes; a volunteer
 * needs 2 minutes plus 1 per km.
 */
class TwoSearchesTest extends IncidentTestBase {

    private RequestStatus incidentStatus(Long id) {
        return incidents.findById(id).orElseThrow().getStatus();
    }

    private AssignmentStatus statusFor(Long incident, Volunteer volunteer) {
        return offerOf(incident, volunteer).getStatus();
    }

    private List<Long> waiting(Long incident) {
        return offers.findByRequestId(incident).stream()
                .filter(offer -> offer.getStatus() == AssignmentStatus.ASSIGNED)
                .map(offer -> offer.getVolunteer().getId()).sorted().toList();
    }

    private void assertCountsFor(boolean nearest, boolean driver, Assignment offer) {
        assertEquals(nearest, offer.isForNearest(), "nearest");
        assertEquals(driver, offer.isForDriver(), "driver");
    }

    private void reject(Long incident, Volunteer volunteer) throws Exception {
        ok(volunteerPost(offerOf(incident, volunteer).getToken(), "reject", null));
    }

    private void leave(Long incident, Volunteer volunteer) throws Exception {
        ok(volunteerPost(offerOf(incident, volunteer).getToken(), "cancel", "{}"));
    }

    private void iCanHelp(Raised incident, int number) throws Exception {
        assertEquals(202, call("POST", "/api/reporter/" + incident.reporterToken() + "/help",
                "{\"phoneNumber\":\"%010d\"}".formatted(number)).status());
    }

    // ---- Rules 1 to 3 ----

    @Test
    void bothOffersGoOutTogether() throws Exception {
        Volunteer helper = volunteer(1, Tier.HELPER, 1);
        Volunteer driver = volunteer(2, Tier.TRANSPORTER, 5);
        Long incident = raise().id();

        assertEquals(List.of(helper.getId(), driver.getId()), waiting(incident));
        assertCountsFor(true, false, offerOf(incident, helper));
        assertCountsFor(false, true, offerOf(incident, driver));
        assertEquals(offerOf(incident, helper).getExpiresAt(), offerOf(incident, driver).getExpiresAt());
        var detail = detail(incident);
        assertEquals("Demo Volunteer 1", detail.at("/nearest/volunteerName").asText());
        assertEquals("Demo Volunteer 2", detail.at("/driver/volunteerName").asText());

        // Neither search sends a second offer while its first one waits.
        triggers.checkOffers();
        assertEquals(2, offers.findByRequestId(incident).size());
    }

    @Test
    void theSamePersonNextInBothGetsOneOffer_andFillsBothOnAccepting() throws Exception {
        Volunteer driver = volunteer(1, Tier.TRANSPORTER, 1);
        volunteer(2, Tier.HELPER, 2);
        volunteer(3, Tier.TRANSPORTER, 3);
        Long incident = raise().id();

        assertEquals(1, offers.findByRequestId(incident).size());
        assertCountsFor(true, true, offerOf(incident, driver));

        accept(incident, driver);
        triggers.checkOffers();
        assertEquals(1, offers.findByRequestId(incident).size());
        assertCountsFor(true, true, offerOf(incident, driver));
    }

    @Test
    void afterTheSharedOfferIsRejected_theSearchesGoSeparateWays() throws Exception {
        Volunteer both = volunteer(1, Tier.TRANSPORTER, 1);
        Volunteer helper = volunteer(2, Tier.HELPER, 2);
        Volunteer driver = volunteer(3, Tier.TRANSPORTER, 3);
        Long incident = raise().id();
        reject(incident, both);

        assertEquals(List.of(helper.getId(), driver.getId()), waiting(incident));
        // Nobody else is free. The driver has an offer already, so they do not get a second one.
        reject(incident, helper);
        assertEquals(List.of(driver.getId()), waiting(incident));
        assertEquals(3, offers.findByRequestId(incident).size());
    }

    // ---- Rule 4 ----

    @Test
    void aDriverWhoAcceptsAsNearestFillsBoth_andTheWaitingDriverOfferIsWithdrawn() throws Exception {
        Volunteer helper = volunteer(1, Tier.HELPER, 5);
        Volunteer firstDriver = volunteer(2, Tier.TRANSPORTER, 10);
        Volunteer secondDriver = volunteer(3, Tier.TRANSPORTER, 12);
        Long incident = raise().id();
        reject(incident, helper);
        assertCountsFor(true, false, offerOf(incident, secondDriver));

        accept(incident, secondDriver);

        assertCountsFor(true, true, offerOf(incident, secondDriver));
        assertEquals(AssignmentStatus.CANCELLED, statusFor(incident, firstDriver));
        assertRefused(409, "OFFER_TAKEN", volunteerPost(offerOf(incident, firstDriver).getToken(), "accept", null));
        triggers.checkOffers();
        assertFalse(hasWaitingOffer(incident));
        assertEquals(VolunteerStatus.AVAILABLE, statusOf(firstDriver));
    }

    @Test
    void aTransporterWhoArrivesAfterTheAmbulanceFillsOnlyNearest() throws Exception {
        Volunteer slow = volunteer(1, Tier.TRANSPORTER, 30);
        Long incident = raise().id();
        accept(incident, slow);
        assertCountsFor(true, false, offerOf(incident, slow));

        Volunteer driver = volunteer(2, Tier.TRANSPORTER, 10);
        triggers.checkOffers();
        assertEquals(List.of(driver.getId()), waiting(incident));
        assertCountsFor(false, true, offerOf(incident, driver));
    }

    // ---- Rule 5 ----

    @Test
    void afterADriverAccepts_onlyPeopleWhoArriveSoonerAreAsked() throws Exception {
        Volunteer near = volunteer(1, Tier.HELPER, 1);
        Volunteer alsoSooner = volunteer(2, Tier.HELPER, 3);
        Volunteer driver = volunteer(3, Tier.TRANSPORTER, 5);
        Volunteer later = volunteer(4, Tier.HELPER, 8);
        Long incident = raise().id();
        accept(incident, driver);

        assertEquals(RequestStatus.ASSIGNED, incidentStatus(incident));
        assertEquals(List.of(near.getId()), waiting(incident));
        reject(incident, near);
        assertEquals(List.of(alsoSooner.getId()), waiting(incident));
        reject(incident, alsoSooner);
        clock.advance(Duration.ofMinutes(10));
        triggers.checkOffers();

        assertFalse(hasWaitingOffer(incident));
        assertNull(offerOf(incident, later));
        assertEquals(RequestStatus.ASSIGNED, incidentStatus(incident));
    }

    @Test
    void aWaitingOfferToSomeoneWhoArrivesLaterIsWithdrawn_andTheyAreAskedIfTheDriverLeaves() throws Exception {
        Volunteer near = volunteer(1, Tier.HELPER, 1);
        Volunteer driver = volunteer(2, Tier.TRANSPORTER, 5);
        Volunteer later = volunteer(3, Tier.HELPER, 8);
        Long incident = raise().id();
        reject(incident, near);
        assertEquals(List.of(driver.getId(), later.getId()), waiting(incident));

        accept(incident, driver);
        assertEquals(AssignmentStatus.CANCELLED, statusFor(incident, later));

        leave(incident, driver);
        assertEquals(List.of(later.getId()), waiting(incident));
    }

    // ---- Rule 6 ----

    @Test
    void ifTheNearestLeaves_onlyThatSearchRestarts() throws Exception {
        Volunteer near = volunteer(1, Tier.HELPER, 1);
        Volunteer next = volunteer(2, Tier.HELPER, 2);
        Volunteer driver = volunteer(3, Tier.TRANSPORTER, 5);
        volunteer(4, Tier.TRANSPORTER, 6);
        Long incident = raise().id();
        accept(incident, near);
        accept(incident, driver);
        assertFalse(hasWaitingOffer(incident));

        leave(incident, near);

        assertEquals(RequestStatus.ASSIGNED, incidentStatus(incident));
        assertEquals(AssignmentStatus.ACCEPTED, statusFor(incident, driver));
        assertEquals(VolunteerStatus.BUSY, statusOf(driver));
        assertEquals(VolunteerStatus.AVAILABLE, statusOf(near));
        assertEquals(List.of(next.getId()), waiting(incident));
        assertCountsFor(true, false, offerOf(incident, next));
    }

    @Test
    void ifTheDriverLeaves_onlyThatSearchRestarts() throws Exception {
        Volunteer near = volunteer(1, Tier.HELPER, 1);
        volunteer(2, Tier.HELPER, 2);
        Volunteer driver = volunteer(3, Tier.TRANSPORTER, 5);
        Volunteer nextDriver = volunteer(4, Tier.TRANSPORTER, 6);
        Long incident = raise().id();
        accept(incident, near);
        accept(incident, driver);

        leave(incident, driver);

        assertEquals(RequestStatus.ASSIGNED, incidentStatus(incident));
        assertEquals(AssignmentStatus.ACCEPTED, statusFor(incident, near));
        assertEquals(List.of(nextDriver.getId()), waiting(incident));
        assertCountsFor(false, true, offerOf(incident, nextDriver));
    }

    @Test
    void ifTheOnePersonWhoFilledBothLeaves_bothRestart() throws Exception {
        Volunteer both = volunteer(1, Tier.TRANSPORTER, 1);
        Volunteer helper = volunteer(2, Tier.HELPER, 2);
        Volunteer driver = volunteer(3, Tier.TRANSPORTER, 3);
        Long incident = raise().id();
        accept(incident, both);

        leave(incident, both);

        assertEquals(RequestStatus.CREATED, incidentStatus(incident));
        assertEquals(List.of(helper.getId(), driver.getId()), waiting(incident));
    }

    @Test
    void ifTheDriverLeavesAndTheOtherVolunteerCanDrive_theyBecomeTheDriver() throws Exception {
        Volunteer helper = volunteer(1, Tier.HELPER, 1);
        Volunteer driver = volunteer(2, Tier.TRANSPORTER, 5);
        Long incident = raise().id();
        accept(incident, driver);
        Volunteer nearerDriver = volunteer(3, Tier.TRANSPORTER, 3);
        reject(incident, helper);
        accept(incident, nearerDriver);
        assertCountsFor(true, false, offerOf(incident, nearerDriver));
        assertCountsFor(false, true, offerOf(incident, driver));

        leave(incident, driver);

        assertCountsFor(true, true, offerOf(incident, nearerDriver));
        assertFalse(hasWaitingOffer(incident));
    }

    // ---- Rule 7 ----

    @Test
    void iCanHelpReplacesOnlyTheWaitingNearestOffer() throws Exception {
        Volunteer near = volunteer(1, Tier.HELPER, 1);
        Volunteer driver = volunteer(2, Tier.TRANSPORTER, 5);
        Volunteer atTheScene = volunteer(3, Tier.HELPER, 60);
        Raised incident = raise();

        iCanHelp(incident, 3);

        assertEquals(AssignmentStatus.CANCELLED, statusFor(incident.id(), near));
        assertEquals(List.of(driver.getId(), atTheScene.getId()), waiting(incident.id()));

        // They may be at the crash already, so a driver who accepts does not push them out.
        accept(incident.id(), driver);
        accept(incident.id(), atTheScene);
        assertCountsFor(true, false, offerOf(incident.id(), atTheScene));
        assertCountsFor(false, true, offerOf(incident.id(), driver));
    }

    @Test
    void iCanHelpDoesNothingIfTheNearestSearchIsFilled() throws Exception {
        Volunteer near = volunteer(1, Tier.HELPER, 1);
        Volunteer driver = volunteer(2, Tier.TRANSPORTER, 5);
        Volunteer another = volunteer(3, Tier.TRANSPORTER, 6);
        Raised incident = raise();
        accept(incident.id(), near);

        iCanHelp(incident, 3);

        assertNull(offerOf(incident.id(), another));
        assertEquals(List.of(driver.getId()), waiting(incident.id()));
    }

    @Test
    void whoeverWasAskedForBothIsStillAskedAsDriver_untilTheOneAtTheSceneAccepts() throws Exception {
        Volunteer both = volunteer(1, Tier.TRANSPORTER, 1);
        Volunteer atTheScene = volunteer(2, Tier.TRANSPORTER, 5);
        Raised incident = raise();

        iCanHelp(incident, 2);
        assertEquals(List.of(both.getId(), atTheScene.getId()), waiting(incident.id()));
        assertCountsFor(false, true, offerOf(incident.id(), both));
        assertCountsFor(true, false, offerOf(incident.id(), atTheScene));

        accept(incident.id(), atTheScene);
        assertCountsFor(true, true, offerOf(incident.id(), atTheScene));
        assertEquals(AssignmentStatus.CANCELLED, statusFor(incident.id(), both));
    }

    @Test
    void iCanHelpNeverGivesOnePersonTwoOffers() throws Exception {
        Volunteer near = volunteer(1, Tier.HELPER, 1);
        Volunteer driver = volunteer(2, Tier.TRANSPORTER, 5);
        Raised incident = raise();
        iCanHelp(incident, 2);
        assertEquals(List.of(near.getId(), driver.getId()), waiting(incident.id()));
        assertEquals(2, offers.findByRequestId(incident.id()).size());
    }

    // ---- Rule 8, and asking again ----

    @Test
    void assignedOnceOneHasAccepted_andUnassignedOnlyWhenNobodyIsAskedAnyMore() throws Exception {
        Volunteer near = volunteer(1, Tier.HELPER, 1);
        Volunteer driver = volunteer(2, Tier.TRANSPORTER, 5);
        Long incident = raise().id();
        reject(incident, near);
        assertEquals(RequestStatus.CREATED, incidentStatus(incident), "The driver is still being asked");
        reject(incident, driver);
        assertEquals(RequestStatus.UNASSIGNED, incidentStatus(incident));

        jdbc.update("UPDATE volunteers SET status = 'INACTIVE'");
        near = volunteer(3, Tier.HELPER, 1);
        driver = volunteer(4, Tier.TRANSPORTER, 5);
        incident = raise().id();
        accept(incident, near);
        assertEquals(RequestStatus.ASSIGNED, incidentStatus(incident));
        assertEquals(List.of(driver.getId()), waiting(incident));
        reject(incident, driver);
        assertEquals(RequestStatus.ASSIGNED, incidentStatus(incident));
    }

    @Test
    void theDriverSearchAsksAgainOnItsOwn_atMostThreeTimes() throws Exception {
        Volunteer near = volunteer(1, Tier.HELPER, 1);
        Volunteer driver = volunteer(2, Tier.TRANSPORTER, 5);
        Long incident = raise().id();
        accept(incident, near);
        assertFalse(noDriverFound(incident));

        for (int asks = 1; asks <= 3; asks++) {
            assertEquals(List.of(driver.getId()), waiting(incident));
            assertEquals(asks, askedBy(incident, SearchType.DRIVER).size());
            letOffersRunOut();
            assertTrue(noDriverFound(incident));
            assertFalse(detail(incident).at("/summary/noVolunteerAlert").asBoolean(), "Someone is helping");
            clock.advance(Duration.ofSeconds(119));
            triggers.checkOffers();
            assertFalse(hasWaitingOffer(incident));
            clock.advance(Duration.ofSeconds(1));
            triggers.checkOffers();
        }
        assertFalse(hasWaitingOffer(incident));
        assertEquals(List.of(near.getId()), askedBy(incident, SearchType.NEAREST));
    }

    @Test
    void whenBothRunOut_bothAreAskedAgain_andTheAlertIsOn() throws Exception {
        Volunteer near = volunteer(1, Tier.HELPER, 1);
        Volunteer driver = volunteer(2, Tier.TRANSPORTER, 5);
        Long incident = raise().id();
        letOffersRunOut();
        assertTrue(detail(incident).at("/summary/noVolunteerAlert").asBoolean());
        assertFalse(noDriverFound(incident), "That text is only for when someone has accepted");
        clock.advance(Duration.ofMinutes(2));
        triggers.checkOffers();
        assertEquals(List.of(near.getId(), driver.getId()), waiting(incident));
        assertEquals(4, offers.findByRequestId(incident).size());
    }

    private boolean noDriverFound(Long incident) throws Exception {
        return detail(incident).at("/summary/noDriverFound").asBoolean();
    }

    @Test
    void ifThePlaceChanges_aDriverWhoNoLongerBeatsTheAmbulanceIsNotAskedToDrive() throws Exception {
        volunteer(1, Tier.HELPER, 1);
        Volunteer driver = volunteer(2, Tier.TRANSPORTER, 5);
        Raised incident = raise();
        // Close to the other ambulance base, about 41 km from both volunteers.
        ok(call("PUT", "/api/reporter/" + incident.reporterToken() + "/location",
                "{\"latitude\":21.0,\"longitude\":84.79}"));
        assertEquals(AssignmentStatus.CANCELLED, statusFor(incident.id(), driver));
    }

    // ---- At the same moment, with real threads and the real database ----

    private String acceptCode(String token) throws Exception {
        Reply reply = volunteerPost(token, "accept", null);
        return reply.status() == 200 ? "OK" : reply.status() + " " + reply.code();
    }

    private void assertAtMostOnePerSearch(Long incident) {
        for (SearchType search : SearchType.values()) {
            for (AssignmentStatus status : List.of(AssignmentStatus.ASSIGNED, AssignmentStatus.ACCEPTED)) {
                long count = offers.findByRequestId(incident).stream()
                        .filter(offer -> offer.getStatus() == status && offer.isFor(search)).count();
                assertTrue(count <= 1, () -> count + " " + status + " in " + search);
            }
        }
    }

    @Test
    void twoPeopleAcceptingDifferentSearchesAtTheSameMoment_bothSucceed() throws Exception {
        for (int round = 0; round < 10; round++) {
            Volunteer near = volunteer(100 + round, Tier.HELPER, 1);
            Volunteer driver = volunteer(200 + round, Tier.TRANSPORTER, 5);
            Long incident = raise().id();
            String nearToken = offerOf(incident, near).getToken();
            String driverToken = offerOf(incident, driver).getToken();

            assertEquals(List.of("OK", "OK"),
                    atTheSameTime(() -> acceptCode(nearToken), () -> acceptCode(driverToken)));

            assertCountsFor(true, false, offerOf(incident, near));
            assertCountsFor(false, true, offerOf(incident, driver));
            assertEquals(RequestStatus.ASSIGNED, incidentStatus(incident));
        }
    }

    /** Whoever is first, the other one's search may be filled by it. Never two people in one search. */
    @Test
    void twoDriversAcceptingAtTheSameMoment_neverShareASearch() throws Exception {
        for (int round = 0; round < 10; round++) {
            Volunteer helper = volunteer(100 + round, Tier.HELPER, 1);
            Volunteer first = volunteer(200 + round, Tier.TRANSPORTER, 5);
            Volunteer second = volunteer(300 + round, Tier.TRANSPORTER, 6);
            Long incident = raise().id();
            reject(incident, helper);
            String firstToken = offerOf(incident, first).getToken();
            String secondToken = offerOf(incident, second).getToken();

            List<String> results = atTheSameTime(() -> acceptCode(firstToken), () -> acceptCode(secondToken));

            assertTrue(results.contains("OK"), results.toString());
            assertAtMostOnePerSearch(incident);
            assertEquals(1, offers.findByRequestId(incident).stream()
                    .filter(offer -> offer.getStatus() == AssignmentStatus.ACCEPTED && offer.isForDriver()).count());
            jdbc.update("UPDATE volunteers SET status = 'INACTIVE'");
        }
    }

    @Test
    void twoIncidentsAtTheSameMoment_neverShareAVolunteer_andNeverBlockEachOther() throws Exception {
        for (int round = 0; round < 10; round++) {
            for (int i = 0; i < 2; i++) {
                volunteer(100 + 10 * round + i, Tier.HELPER, 1 + i);
                volunteer(300 + 10 * round + i, Tier.TRANSPORTER, 5 + i);
            }
            List<String> raised = atTheSameTime(() -> raise().id().toString(), () -> raise().id().toString());

            List<Long> asked = raised.stream().flatMap(id -> waiting(Long.valueOf(id)).stream()).toList();
            assertEquals(4, asked.size(), "Four volunteers for four searches");
            assertEquals(4, new HashSet<>(asked).size());
            raised.forEach(id -> assertAtMostOnePerSearch(Long.valueOf(id)));
            jdbc.update("UPDATE volunteers SET status = 'INACTIVE'");
        }
    }

    /** Closing an incident is the only change that frees two volunteers in one transaction. */
    @Test
    void closingAnIncidentWithTwoVolunteersWhileAnotherIsSearching_doesNotDeadlock() throws Exception {
        for (int round = 0; round < 10; round++) {
            Volunteer near = volunteer(100 + round, Tier.HELPER, 1);
            Volunteer driver = volunteer(200 + round, Tier.TRANSPORTER, 5);
            Long closing = raise().id();
            accept(closing, near);
            accept(closing, driver);

            List<String> results = atTheSameTime(
                    () -> String.valueOf(dispatcherPost(closing, "complete", null).status()),
                    () -> raise().id().toString());

            assertEquals("200", results.getFirst());
            Long other = Long.valueOf(results.get(1));
            triggers.checkOffers();
            assertEquals(List.of(near.getId(), driver.getId()), waiting(other));
            jdbc.update("UPDATE volunteers SET status = 'INACTIVE'");
        }
    }
}
