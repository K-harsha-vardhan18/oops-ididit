package com.emergency.dispatch.service;

import com.emergency.dispatch.dto.request.HelpRequestCreateRequest;
import com.emergency.dispatch.dto.request.HelpRequestResponse;
import com.emergency.dispatch.entity.HelpRequest;
import com.emergency.dispatch.entity.Hub;
import com.emergency.dispatch.entity.enums.RequestStatus;
import com.emergency.dispatch.entity.enums.Speciality;
import com.emergency.dispatch.entity.enums.Urgency;
import com.emergency.dispatch.exception.BusinessException;
import com.emergency.dispatch.exception.ResourceNotFoundException;
import com.emergency.dispatch.mapper.HelpRequestMapper;
import com.emergency.dispatch.repository.HelpRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HelpRequestServiceTest {

    @Mock
    private HelpRequestRepository helpRequestRepository;

    @Spy
    private HelpRequestMapper helpRequestMapper = new HelpRequestMapper();

    @Mock
    private DispatchService dispatchService;

    @Mock
    private AssignmentService assignmentService;

    @Mock
    private Clock clock;

    @InjectMocks
    private HelpRequestService helpRequestService;

    private Hub hub;

    @BeforeEach
    void setUp() {
        hub = Hub.builder()
                .id(1L)
                .name("Central")
                .latitude(12.97)
                .longitude(77.59)
                .build();
    }

    @Test
    void create_savesRequestAndDispatches() {
        HelpRequestCreateRequest createRequest = HelpRequestCreateRequest.builder()
                .requestType(Speciality.MEDICAL)
                .urgency(Urgency.HIGH)
                .latitude(12.9716)
                .longitude(77.5946)
                .build();

        HelpRequest saved = HelpRequest.builder()
                .id(5L)
                .requestType(Speciality.MEDICAL)
                .urgency(Urgency.HIGH)
                .latitude(12.9716)
                .longitude(77.5946)
                .hub(hub)
                .status(RequestStatus.CREATED)
                .createdAt(Instant.parse("2026-01-01T00:00:00Z"))
                .build();

        when(dispatchService.findNearestHub(12.9716, 77.5946)).thenReturn(hub);
        when(helpRequestRepository.save(any(HelpRequest.class))).thenReturn(saved);
        when(helpRequestRepository.findById(5L)).thenReturn(Optional.of(saved));

        HelpRequestResponse response = helpRequestService.create(createRequest);

        assertEquals(5L, response.getId());
        assertEquals("Central", response.getHubName());
        verify(dispatchService).open(saved);
        verify(dispatchService).offerToNextVolunteer(5L);
    }

    @Test
    void markCompleted_whenAssigned_completesRequest() {
        HelpRequest assigned = HelpRequest.builder()
                .id(5L)
                .requestType(Speciality.MEDICAL)
                .urgency(Urgency.HIGH)
                .latitude(12.9716)
                .longitude(77.5946)
                .hub(hub)
                .status(RequestStatus.ASSIGNED)
                .createdAt(Instant.parse("2026-01-01T00:00:00Z"))
                .build();

        HelpRequest completed = HelpRequest.builder()
                .id(5L)
                .requestType(Speciality.MEDICAL)
                .urgency(Urgency.HIGH)
                .latitude(12.9716)
                .longitude(77.5946)
                .hub(hub)
                .status(RequestStatus.COMPLETED)
                .createdAt(Instant.parse("2026-01-01T00:00:00Z"))
                .build();

        when(helpRequestRepository.findById(5L))
                .thenReturn(Optional.of(assigned))
                .thenReturn(Optional.of(completed));

        HelpRequestResponse response = helpRequestService.markCompleted(5L);

        assertEquals(RequestStatus.COMPLETED, response.getStatus());
        verify(assignmentService).completeActiveAssignmentForRequest(assigned);
    }

    @Test
    void markCompleted_whenNotAssigned_throwsBusinessException() {
        HelpRequest created = HelpRequest.builder()
                .id(5L)
                .requestType(Speciality.MEDICAL)
                .urgency(Urgency.HIGH)
                .latitude(12.9716)
                .longitude(77.5946)
                .hub(hub)
                .status(RequestStatus.CREATED)
                .build();

        when(helpRequestRepository.findById(5L)).thenReturn(Optional.of(created));

        assertThrows(BusinessException.class, () -> helpRequestService.markCompleted(5L));
    }

    @Test
    void findById_whenMissing_throwsResourceNotFoundException() {
        when(helpRequestRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> helpRequestService.findById(99L));
    }
}
