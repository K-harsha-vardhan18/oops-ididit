package com.emergency.dispatch.controller;

import com.emergency.dispatch.config.DispatchProperties;
import com.emergency.dispatch.config.PinConfig;
import com.emergency.dispatch.config.WebConfig;
import com.emergency.dispatch.dto.request.HelpRequestCreateRequest;
import com.emergency.dispatch.dto.request.HelpRequestResponse;
import com.emergency.dispatch.entity.enums.RequestStatus;
import com.emergency.dispatch.entity.enums.Speciality;
import com.emergency.dispatch.entity.enums.Urgency;
import com.emergency.dispatch.exception.GlobalExceptionHandler;
import com.emergency.dispatch.exception.ResourceNotFoundException;
import com.emergency.dispatch.service.HelpRequestService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HelpRequestController.class)
@EnableConfigurationProperties(DispatchProperties.class)
@Import({WebConfig.class, PinConfig.class, GlobalExceptionHandler.class})
class HelpRequestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private HelpRequestService helpRequestService;

    @Test
    void create_returns201() throws Exception {
        HelpRequestResponse response = HelpRequestResponse.builder()
                .id(1L)
                .requestType(Speciality.MEDICAL)
                .urgency(Urgency.HIGH)
                .latitude(12.9716)
                .longitude(77.5946)
                .hubId(1L)
                .hubName("Central")
                .status(RequestStatus.CREATED)
                .createdAt(Instant.parse("2026-01-01T00:00:00Z"))
                .build();

        when(helpRequestService.create(any())).thenReturn(response);

        mockMvc.perform(post("/api/requests").header("X-Dispatcher-Pin", "test-pin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.hubName").value("Central"));
    }

    @Test
    void findById_returns200() throws Exception {
        HelpRequestResponse response = HelpRequestResponse.builder()
                .id(1L)
                .requestType(Speciality.MEDICAL)
                .urgency(Urgency.HIGH)
                .latitude(12.9716)
                .longitude(77.5946)
                .hubId(1L)
                .hubName("Central")
                .status(RequestStatus.ASSIGNED)
                .createdAt(Instant.parse("2026-01-01T00:00:00Z"))
                .build();

        when(helpRequestService.findById(1L)).thenReturn(response);

        mockMvc.perform(get("/api/requests/1").header("X-Dispatcher-Pin", "test-pin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"));
    }

    @Test
    void findById_whenMissing_returns404() throws Exception {
        when(helpRequestService.findById(99L))
                .thenThrow(new ResourceNotFoundException("Request", 99L));

        mockMvc.perform(get("/api/requests/99").header("X-Dispatcher-Pin", "test-pin"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Request not found with id: 99"));
    }

    @Test
    void create_withInvalidBody_returns400() throws Exception {
        HelpRequestCreateRequest invalid = HelpRequestCreateRequest.builder().build();

        mockMvc.perform(post("/api/requests").header("X-Dispatcher-Pin", "test-pin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"));
    }

    @Test
    void markCompleted_returns200() throws Exception {
        HelpRequestResponse response = HelpRequestResponse.builder()
                .id(1L)
                .requestType(Speciality.MEDICAL)
                .urgency(Urgency.HIGH)
                .latitude(12.9716)
                .longitude(77.5946)
                .hubId(1L)
                .hubName("Central")
                .status(RequestStatus.COMPLETED)
                .createdAt(Instant.parse("2026-01-01T00:00:00Z"))
                .build();

        when(helpRequestService.markCompleted(1L)).thenReturn(response);

        mockMvc.perform(put("/api/requests/1/complete").header("X-Dispatcher-Pin", "test-pin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void findAll_returns200() throws Exception {
        when(helpRequestService.findAll()).thenReturn(List.of());

        mockMvc.perform(get("/api/requests").header("X-Dispatcher-Pin", "test-pin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    private static HelpRequestCreateRequest validCreateRequest() {
        return HelpRequestCreateRequest.builder()
                .requestType(Speciality.MEDICAL)
                .urgency(Urgency.HIGH)
                .latitude(12.9716)
                .longitude(77.5946)
                .build();
    }
}
