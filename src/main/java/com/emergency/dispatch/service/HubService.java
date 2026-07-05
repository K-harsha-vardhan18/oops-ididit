package com.emergency.dispatch.service;

import com.emergency.dispatch.dto.hub.HubRequest;
import com.emergency.dispatch.dto.hub.HubResponse;
import com.emergency.dispatch.entity.Hub;
import com.emergency.dispatch.exception.BusinessException;
import com.emergency.dispatch.exception.ResourceNotFoundException;
import com.emergency.dispatch.mapper.HubMapper;
import com.emergency.dispatch.repository.HelpRequestRepository;
import com.emergency.dispatch.repository.HubRepository;
import com.emergency.dispatch.repository.VolunteerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HubService {

    private final HubRepository hubRepository;
    private final HubMapper hubMapper;
    private final VolunteerRepository volunteerRepository;
    private final HelpRequestRepository helpRequestRepository;

    @Transactional
    public HubResponse create(HubRequest request) {
        Hub hub = hubMapper.toEntity(request);
        return hubMapper.toResponse(hubRepository.save(hub));
    }

    public List<HubResponse> findAll() {
        return hubRepository.findAll().stream()
                .map(hubMapper::toResponse)
                .toList();
    }

    public HubResponse findById(Long id) {
        return hubMapper.toResponse(getHub(id));
    }

    @Transactional
    public HubResponse update(Long id, HubRequest request) {
        Hub hub = getHub(id);
        hubMapper.updateEntity(hub, request);
        return hubMapper.toResponse(hubRepository.save(hub));
    }

    @Transactional
    public void delete(Long id) {
        Hub hub = getHub(id);

        if (volunteerRepository.existsByHubId(id)) {
            throw new BusinessException(
                    "Cannot delete hub with assigned volunteers. Delete or reassign volunteers first.",
                    HttpStatus.CONFLICT);
        }
        if (helpRequestRepository.existsByHubId(id)) {
            throw new BusinessException(
                    "Cannot delete hub with linked help requests. Requests are kept for reporting.",
                    HttpStatus.CONFLICT);
        }

        hubRepository.delete(hub);
    }

    Hub getHub(Long id) {
        return hubRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hub", id));
    }
}
