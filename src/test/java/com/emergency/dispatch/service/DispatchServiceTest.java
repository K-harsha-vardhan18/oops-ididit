package com.emergency.dispatch.service;

import com.emergency.dispatch.config.DispatchProperties;
import com.emergency.dispatch.entity.Assignment;
import com.emergency.dispatch.entity.HelpRequest;
import com.emergency.dispatch.entity.Hub;
import com.emergency.dispatch.entity.Volunteer;
import com.emergency.dispatch.entity.enums.AssignmentStatus;
import com.emergency.dispatch.entity.enums.RequestStatus;
import com.emergency.dispatch.entity.enums.Speciality;
import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.entity.enums.Urgency;
import com.emergency.dispatch.entity.enums.VolunteerStatus;
import com.emergency.dispatch.exception.BusinessException;
import com.emergency.dispatch.exception.ResourceNotFoundException;
import com.emergency.dispatch.repository.AssignmentRepository;
import com.emergency.dispatch.repository.HelpRequestRepository;
import com.emergency.dispatch.repository.HubRepository;
import com.emergency.dispatch.repository.VolunteerCandidate;
import com.emergency.dispatch.repository.VolunteerRepository;
import com.emergency.dispatch.routing.CareTimings;
import com.emergency.dispatch.routing.MapDataService;
import com.emergency.dispatch.routing.RoadMap;
import com.emergency.dispatch.routing.TravelTimeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.emergency.dispatch.config.DispatchConstants.ACTIVE_ASSIGNMENT_STATUSES;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DispatchServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    @Mock
    private HubRepository hubRepository;

    @Mock
    private AssignmentRepository assignmentRepository;

    @Mock
    private VolunteerRepository volunteerRepository;

    @Mock
    private HelpRequestRepository helpRequestRepository;

    @Mock
    private TravelTimeService travelTimeService;

    @Mock
    private MapDataService mapDataService;

    @Mock
    private SmsService smsService;

    private DispatchService dispatchService;

    @BeforeEach
    void setUp() {
        DispatchProperties properties = new DispatchProperties("test-pin", "http://localhost",
                Duration.ofSeconds(30), Duration.ofSeconds(1), Duration.ofMinutes(2), 3, Duration.ofSeconds(30),
                new DispatchProperties.DemoData(false), new CareTimings(3, 2, 2, 3, 3, 5));
        dispatchService = new DispatchService(hubRepository, assignmentRepository, volunteerRepository,
                helpRequestRepository, travelTimeService, mapDataService, mock(NoticeService.class), smsService,
                properties, mock(ApplicationEventPublisher.class), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void findNearestHub_returnsClosestHub() {
        Hub near = hub(1L, "Near", 12.97, 77.59);
        Hub far = hub(2L, "Far", 13.08, 80.27);
        when(hubRepository.findAll()).thenReturn(List.of(far, near));

        Hub result = dispatchService.findNearestHub(12.9716, 77.5946);

        assertEquals(1L, result.getId());
    }

    @Test
    void rankHubsByDistance_sortsByDistance() {
        Hub near = hub(1L, "Near", 12.97, 77.59);
        Hub far = hub(2L, "Far", 13.08, 80.27);
        when(hubRepository.findAll()).thenReturn(List.of(far, near));

        List<Hub> ranked = dispatchService.rankHubsByDistance(12.9716, 77.5946);

        assertEquals(List.of(1L, 2L), ranked.stream().map(Hub::getId).toList());
    }

    @Test
    void findNearestHub_whenNoHubs_throwsBusinessException() {
        when(hubRepository.findAll()).thenReturn(List.of());

        assertThrows(BusinessException.class,
                () -> dispatchService.findNearestHub(12.9716, 77.5946));
    }

    @Test
    void offerToNextVolunteer_createsAssignmentForEligibleVolunteer() {
        Hub hub = hub(1L, "Central", 12.97, 77.59);
        Volunteer volunteer = volunteer(10L, hub, Speciality.MEDICAL);
        HelpRequest request = request(5L, hub, RequestStatus.CREATED);

        when(helpRequestRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(request));
        when(assignmentRepository.existsByRequestIdAndStatusIn(5L, ACTIVE_ASSIGNMENT_STATUSES))
                .thenReturn(false);
        when(assignmentRepository.findByRequestId(5L)).thenReturn(List.of());
        when(mapDataService.roadMap()).thenReturn(new RoadMap(null, null, List.of(), List.of(), List.of(), ""));
        when(volunteerRepository.findCandidates())
                .thenReturn(List.of(new VolunteerCandidate(10L, 12.98, 77.6, Tier.HELPER)));
        when(volunteerRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(volunteer));
        when(travelTimeService.route(any(), any(), any())).thenReturn(Optional.empty());
        when(assignmentRepository.existsByVolunteerIdAndStatusIn(10L, ACTIVE_ASSIGNMENT_STATUSES))
                .thenReturn(false);
        when(assignmentRepository.save(any(Assignment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        dispatchService.offerToNextVolunteer(5L);

        ArgumentCaptor<Assignment> captor = ArgumentCaptor.forClass(Assignment.class);
        verify(assignmentRepository).save(captor.capture());
        assertEquals(AssignmentStatus.ASSIGNED, captor.getValue().getStatus());
        assertEquals(volunteer, captor.getValue().getVolunteer());
        assertEquals(NOW.plusSeconds(30), captor.getValue().getExpiresAt());
        assertEquals(RequestStatus.CREATED, request.getStatus());
        verify(smsService).sendOffer(captor.getValue());
    }

    @Test
    void offerToNextVolunteer_marksUnassignedWhenNoVolunteers() {
        Hub hub = hub(1L, "Central", 12.97, 77.59);
        HelpRequest request = request(5L, hub, RequestStatus.CREATED);

        when(helpRequestRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(request));
        when(assignmentRepository.existsByRequestIdAndStatusIn(5L, ACTIVE_ASSIGNMENT_STATUSES))
                .thenReturn(false);
        when(assignmentRepository.findByRequestId(5L)).thenReturn(List.of());
        when(mapDataService.roadMap()).thenReturn(new RoadMap(null, null, List.of(), List.of(), List.of(), ""));
        when(volunteerRepository.findCandidates()).thenReturn(List.of());

        dispatchService.offerToNextVolunteer(5L);

        assertEquals(RequestStatus.UNASSIGNED, request.getStatus());
        verify(assignmentRepository, never()).save(any());
    }

    @Test
    void offerToNextVolunteer_skipsWhenActiveAssignmentExists() {
        Hub hub = hub(1L, "Central", 12.97, 77.59);
        HelpRequest request = request(5L, hub, RequestStatus.CREATED);

        when(helpRequestRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(request));
        when(assignmentRepository.existsByRequestIdAndStatusIn(5L, ACTIVE_ASSIGNMENT_STATUSES))
                .thenReturn(true);

        dispatchService.offerToNextVolunteer(5L);

        verify(assignmentRepository, never()).save(any());
        assertEquals(RequestStatus.CREATED, request.getStatus());
    }

    @Test
    void offerToNextVolunteer_whenRequestMissing_throwsNotFound() {
        when(helpRequestRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> dispatchService.offerToNextVolunteer(99L));
    }

    private static Hub hub(Long id, String name, double lat, double lon) {
        return Hub.builder()
                .id(id)
                .name(name)
                .latitude(lat)
                .longitude(lon)
                .build();
    }

    private static Volunteer volunteer(Long id, Hub hub, Speciality speciality) {
        return Volunteer.builder()
                .id(id)
                .name("Volunteer " + id)
                .phoneNumber("0000000001")
                .status(VolunteerStatus.AVAILABLE)
                .specialities(Set.of(speciality))
                .hub(hub)
                .latitude(12.98)
                .longitude(77.6)
                .verified(true)
                .build();
    }

    private static HelpRequest request(Long id, Hub hub, RequestStatus status) {
        return HelpRequest.builder()
                .id(id)
                .requestType(Speciality.MEDICAL)
                .urgency(Urgency.HIGH)
                .latitude(12.9716)
                .longitude(77.5946)
                .hub(hub)
                .status(status)
                .build();
    }
}
