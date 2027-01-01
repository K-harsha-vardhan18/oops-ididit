package com.emergency.dispatch;

import com.emergency.dispatch.repository.HelpRequestRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * The scenario of docs/DEMO.md with nothing replaced: the real map, the real travel times and the
 * made-up demo volunteers. If this fails, the demo no longer works as written.
 */
@SpringBootTest(properties = "dispatch.demo-data.enabled=true")
@AutoConfigureMockMvc
class DemoScenarioTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper json;
    @Autowired private HelpRequestRepository incidents;

    @Test
    void meetIsSuggestedAtTheDemoPlace_andReachesEveryone() throws Exception {
        String reporter = raise(20.90441, 84.49491);
        Long id = incidents.findIdByReporterToken(reporter).orElseThrow();

        // Two people are asked together. The unverified driver is nearer than both, but is never asked.
        JsonNode detail = send("GET", "/api/dispatcher/incidents/" + id, null);
        assertEquals(2, detail.get("offers").size());
        assertEquals("Demo First Aider", detail.at("/nearest/volunteerName").asText());
        assertEquals("Demo Driver One", detail.at("/driver/volunteerName").asText());
        String firstAider = "/api" + detail.at("/nearest/linkPath").asText().replace("/v/", "/volunteer/");
        String volunteer = "/api" + detail.at("/driver/linkPath").asText().replace("/v/", "/volunteer/");
        send("POST", firstAider + "/accept", null);
        send("POST", volunteer + "/accept", null);
        send("POST", firstAider + "/arrived", null);
        send("POST", volunteer + "/arrived", null);
        for (String answer : new String[]{"REACTS:YES", "BREATHING:YES", "BLEEDING:NO", "TRAPPED:NO"}) {
            send("POST", volunteer + "/answers", """
                    {"question":"%s","value":"%s","answeredAt":"2026-12-25T00:00:00Z"}"""
                    .formatted((Object[]) answer.split(":")));
        }

        JsonNode comparison = options(id).get("comparison");
        assertTrue(comparison.get("meetSuggested").asBoolean(), comparison::toPrettyString);
        assertTrue(blocked(id).isEmpty());

        send("POST", "/api/dispatcher/incidents/" + id + "/instructions",
                "{\"instruction\":\"MEET\",\"confirmed\":true,\"answersConfirmedByVoice\":true}");
        String ambulance = "/api/ambulance/" + incidents.findById(id).orElseThrow().getAmbulanceToken();
        assertEquals("MEET", send("GET", "/api/reporter/" + reporter, null).at("/notice/instruction").asText());
        assertFalse(send("GET", volunteer, null).get("routeToMeetingPoint").isEmpty());
        assertEquals("notice.meet", send("GET", volunteer, null).at("/notice/messageKey").asText());
        assertEquals("notice.meet.other", send("GET", firstAider, null).at("/notice/messageKey").asText());
        assertEquals(comparison.at("/meet/meetingPoint/label").asText(),
                send("GET", ambulance, null).at("/notice/meetingPoint/label").asText());
    }

    @Test
    void meetIsNotSuggestedBesideAnAmbulanceBase() throws Exception {
        String reporter = raise(21.07386, 84.34026);
        Long id = incidents.findIdByReporterToken(reporter).orElseThrow();
        assertFalse(options(id).at("/comparison/meetSuggested").asBoolean());
    }

    private String raise(double latitude, double longitude) throws Exception {
        return send("POST", "/api/public/incidents",
                "{\"location\":{\"latitude\":%s,\"longitude\":%s}}".formatted(latitude, longitude)).get("token").asText();
    }

    private JsonNode options(Long id) throws Exception {
        return send("GET", "/api/dispatcher/incidents/" + id + "/options", null);
    }

    private JsonNode blocked(Long id) throws Exception {
        return send("GET", "/api/dispatcher/incidents/" + id, null).get("meetBlockers");
    }

    private JsonNode send(String method, String path, String body) throws Exception {
        var call = request(HttpMethod.valueOf(method), path).header("X-Dispatcher-Pin", "test-pin");
        if (body != null) {
            call.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        var response = mockMvc.perform(call).andReturn().getResponse();
        String content = response.getContentAsString(StandardCharsets.UTF_8);
        assertTrue(response.getStatus() < 300, () -> method + " " + response.getStatus() + " " + content);
        return json.readTree(content);
    }
}
