package com.emergency.dispatch;

import com.emergency.dispatch.config.DispatchProperties;
import com.emergency.dispatch.entity.Volunteer;
import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.repository.VolunteerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Checks the settings, the made-up demo data and the map endpoint. */
@SpringBootTest(properties = "dispatch.demo-data.enabled=true")
@AutoConfigureMockMvc
class FoundationTest {

    @Autowired private DispatchProperties properties;
    @Autowired private VolunteerRepository volunteers;
    @Autowired private MockMvc mockMvc;

    @Test
    void settingsAreRead() {
        assertEquals("test-pin", properties.pin());
        assertEquals(Duration.ofSeconds(30), properties.offerTimeout());
        assertEquals(5, properties.timings().minContactGain());
    }

    @Test
    void demoDataIsMadeUpAndCoversEveryCase() {
        var all = volunteers.findAll();
        assertEquals(5, all.size());
        assertTrue(all.stream().allMatch(v -> v.getName().startsWith("Demo ")));
        assertTrue(all.stream().allMatch(v -> v.getPhoneNumber().startsWith("000000000")));
        for (Tier tier : Tier.values()) {
            assertTrue(all.stream().anyMatch(v -> v.getTier() == tier && v.isVerified()), tier.name());
        }
        assertTrue(all.stream().anyMatch(v -> !v.isVerified()));
        assertTrue(all.stream().map(Volunteer::getLatitude).allMatch(lat -> lat > 20.90 && lat < 21.25));
    }

    @Test
    void mapIsPublicAndCreditsOpenStreetMap() throws Exception {
        mockMvc.perform(get("/api/public/map"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hospitals[0].location.latitude").isNumber())
                .andExpect(jsonPath("$.attribution").value(org.hamcrest.Matchers.containsString("ODbL")));
    }
}
