package com.emergency.dispatch.support;

import com.emergency.dispatch.entity.Assignment;
import com.emergency.dispatch.entity.Hub;
import com.emergency.dispatch.entity.Volunteer;
import com.emergency.dispatch.entity.enums.AssignmentStatus;
import com.emergency.dispatch.entity.enums.SearchType;
import com.emergency.dispatch.entity.enums.Speciality;
import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.entity.enums.VolunteerStatus;
import com.emergency.dispatch.repository.AssignmentRepository;
import com.emergency.dispatch.repository.HelpRequestRepository;
import com.emergency.dispatch.repository.HubRepository;
import com.emergency.dispatch.repository.VolunteerRepository;
import com.emergency.dispatch.service.DispatchTriggers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/** Starts the whole app on a real H2 database with the fake world, and calls it the way the pages do. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestWorld.class)
public abstract class IncidentTestBase {

    protected static final String CRASH_BODY = "{\"location\":{\"latitude\":21.0,\"longitude\":84.4}}";
    protected static final String CONFIRMED_MEET =
            "{\"instruction\":\"MEET\",\"confirmed\":true,\"answersConfirmedByVoice\":true}";

    @Autowired protected MockMvc mockMvc;
    @Autowired protected ObjectMapper json;
    @Autowired protected TestWorld.TestClock clock;
    @Autowired protected HubRepository hubs;
    @Autowired protected VolunteerRepository volunteers;
    @Autowired protected AssignmentRepository offers;
    @Autowired protected HelpRequestRepository incidents;
    @Autowired protected DispatchTriggers triggers;
    @Autowired protected JdbcTemplate jdbc;

    protected Hub hub;

    @BeforeEach
    protected void cleanWorld() {
        for (String table : List.of("notice_acks", "incident_notices", "incident_answers", "mock_sms",
                "assignments", "requests", "volunteer_specialities", "volunteers", "hubs")) {
            jdbc.update("DELETE FROM " + table);
        }
        clock.reset();
        TestWorld.meetingPointExists = true;
        TestWorld.BAD_ROAD_LATITUDES.clear();
        hub = hubs.save(Hub.builder().name("Demo hub").latitude(21.05).longitude(84.4).build());
    }

    // ---- People ----

    /** A verified, available volunteer about this many km (and minutes) north of the crash. */
    protected Volunteer volunteer(int number, Tier tier, double km) {
        return volunteers.save(newVolunteer(number, tier, km).build());
    }

    protected Volunteer.VolunteerBuilder newVolunteer(int number, Tier tier, double km) {
        return Volunteer.builder()
                .name("Demo Volunteer " + number)
                .phoneNumber("%010d".formatted(number))
                .hub(hub)
                .specialities(Set.of(Speciality.GENERAL_SUPPORT))
                .latitude(21.0 + km / 111.195)
                .longitude(84.4)
                .tier(tier)
                .verified(true);
    }

    protected VolunteerStatus statusOf(Volunteer volunteer) {
        return volunteers.findById(volunteer.getId()).orElseThrow().getStatus();
    }

    // ---- Incidents and offers ----

    protected record Raised(Long id, String reporterToken, String ambulanceToken) {
    }

    protected Raised raise() throws Exception {
        return raise(CRASH_BODY);
    }

    protected Raised raise(String body) throws Exception {
        String token = ok(call("POST", "/api/public/incidents", body), 201).get("token").asText();
        Long id = incidents.findIdByReporterToken(token).orElseThrow();
        return new Raised(id, token, incidents.findById(id).orElseThrow().getAmbulanceToken());
    }

    protected Assignment waitingOffer(Long incidentId) {
        return offers.findByRequestIdAndStatusIn(incidentId, Set.of(AssignmentStatus.ASSIGNED)).getFirst();
    }

    protected boolean hasWaitingOffer(Long incidentId) {
        return offers.existsByRequestIdAndStatusIn(incidentId, Set.of(AssignmentStatus.ASSIGNED));
    }

    /** @return the volunteer who is being asked now */
    protected Long askedVolunteer(Long incidentId) {
        return waitingOffer(incidentId).getVolunteer().getId();
    }

    /** @return the volunteers one search has asked, in that order */
    protected List<Long> askedBy(Long incidentId, SearchType search) {
        return offers.findByRequestId(incidentId).stream()
                .filter(offer -> offer.isFor(search))
                .sorted(Comparator.comparing(Assignment::getId))
                .map(offer -> offer.getVolunteer().getId())
                .toList();
    }

    /** @return this volunteer's newest offer for the incident, or null */
    protected Assignment offerOf(Long incidentId, Volunteer volunteer) {
        return offers.findByRequestId(incidentId).stream()
                .filter(offer -> offer.getVolunteer().getId().equals(volunteer.getId()))
                .max(Comparator.comparing(Assignment::getId)).orElse(null);
    }

    /** Accepts this volunteer's offer and returns its token. */
    protected String accept(Long incidentId, Volunteer volunteer) throws Exception {
        String token = offerOf(incidentId, volunteer).getToken();
        ok(volunteerPost(token, "accept", null));
        return token;
    }

    protected void letOffersRunOut() {
        clock.advance(Duration.ofSeconds(30));
        triggers.checkOffers();
    }

    // ---- Two things at the same moment, with real threads ----

    protected static List<String> atTheSameTime(Callable<String> one, Callable<String> two) throws Exception {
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

    /** Accepts the waiting offer and returns its token. */
    protected String acceptWaiting(Long incidentId) throws Exception {
        String token = waitingOffer(incidentId).getToken();
        ok(volunteerPost(token, "accept", null));
        return token;
    }

    protected AssignmentStatus offerStatus(String token) {
        return offers.findById(offers.findIdByToken(token).orElseThrow()).orElseThrow().getStatus();
    }

    protected JsonNode detail(Long incidentId) throws Exception {
        return ok(call("GET", "/api/dispatcher/incidents/" + incidentId, null));
    }

    // ---- HTTP ----

    protected record Reply(int status, JsonNode body) {
        public String code() {
            return body.path("code").asText();
        }
    }

    protected Reply volunteerPost(String token, String action, String body) throws Exception {
        return call("POST", "/api/volunteer/" + token + "/" + action, body);
    }

    protected Reply dispatcherPost(Long incidentId, String action, String body) throws Exception {
        return call("POST", "/api/dispatcher/incidents/" + incidentId + "/" + action, body);
    }

    /** Sends the right PIN to the paths that need it. */
    protected Reply call(String method, String path, String body) throws Exception {
        boolean open = path.startsWith("/api/public") || path.startsWith("/api/reporter/")
                || path.startsWith("/api/volunteer/") || path.startsWith("/api/ambulance/");
        return call(method, path, body, open ? null : "test-pin");
    }

    protected Reply call(String method, String path, String body, String pin) throws Exception {
        MockHttpServletRequestBuilder request = request(HttpMethod.valueOf(method), path);
        if (pin != null) {
            request.header("X-Dispatcher-Pin", pin);
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        var response = mockMvc.perform(request).andReturn().getResponse();
        String content = response.getContentAsString(StandardCharsets.UTF_8);
        return new Reply(response.getStatus(), content.isEmpty() ? json.createObjectNode() : json.readTree(content));
    }

    protected static JsonNode ok(Reply reply) {
        return ok(reply, 200);
    }

    protected static JsonNode ok(Reply reply, int expectedStatus) {
        assertEquals(expectedStatus, reply.status(), () -> reply.body().toString());
        return reply.body();
    }

    protected static void assertRefused(int status, String code, Reply reply) {
        assertEquals(status, reply.status(), () -> reply.body().toString());
        assertEquals(code, reply.code());
    }
}
