package com.emergency.dispatch.service;

import com.emergency.dispatch.entity.Hub;
import com.emergency.dispatch.exception.BusinessException;
import com.emergency.dispatch.exception.ResourceNotFoundException;
import com.emergency.dispatch.mapper.HubMapper;
import com.emergency.dispatch.repository.HelpRequestRepository;
import com.emergency.dispatch.repository.HubRepository;
import com.emergency.dispatch.repository.VolunteerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HubServiceTest {

    @Mock
    private HubRepository hubRepository;

    @Spy
    private HubMapper hubMapper = new HubMapper();

    @Mock
    private VolunteerRepository volunteerRepository;

    @Mock
    private HelpRequestRepository helpRequestRepository;

    @InjectMocks
    private HubService hubService;

    @Test
    void delete_whenNoVolunteersOrRequests_deletesHub() {
        Hub hub = Hub.builder().id(1L).name("Central").latitude(12.97).longitude(77.59).build();
        when(hubRepository.findById(1L)).thenReturn(Optional.of(hub));
        when(volunteerRepository.existsByHubId(1L)).thenReturn(false);
        when(helpRequestRepository.existsByHubId(1L)).thenReturn(false);

        hubService.delete(1L);

        verify(hubRepository).delete(hub);
    }

    @Test
    void delete_whenVolunteersExist_throwsConflict() {
        Hub hub = Hub.builder().id(1L).name("Central").latitude(12.97).longitude(77.59).build();
        when(hubRepository.findById(1L)).thenReturn(Optional.of(hub));
        when(volunteerRepository.existsByHubId(1L)).thenReturn(true);

        assertThrows(BusinessException.class, () -> hubService.delete(1L));
        verify(hubRepository, never()).delete(hub);
    }

    @Test
    void delete_whenRequestsExist_throwsConflict() {
        Hub hub = Hub.builder().id(1L).name("Central").latitude(12.97).longitude(77.59).build();
        when(hubRepository.findById(1L)).thenReturn(Optional.of(hub));
        when(volunteerRepository.existsByHubId(1L)).thenReturn(false);
        when(helpRequestRepository.existsByHubId(1L)).thenReturn(true);

        assertThrows(BusinessException.class, () -> hubService.delete(1L));
        verify(hubRepository, never()).delete(hub);
    }

    @Test
    void delete_whenHubMissing_throwsNotFound() {
        when(hubRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> hubService.delete(99L));
    }
}
