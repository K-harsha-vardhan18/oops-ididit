package com.emergency.dispatch.service;

import com.emergency.dispatch.config.DispatchConstants;
import com.emergency.dispatch.dto.request.HelpRequestCreateRequest;
import com.emergency.dispatch.dto.request.HelpRequestResponse;
import com.emergency.dispatch.entity.HelpRequest;
import com.emergency.dispatch.entity.Hub;
import com.emergency.dispatch.entity.enums.RequestStatus;
import com.emergency.dispatch.exception.BusinessException;
import com.emergency.dispatch.exception.ResourceNotFoundException;
import com.emergency.dispatch.mapper.HelpRequestMapper;
import com.emergency.dispatch.repository.HelpRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HelpRequestService {

    private final HelpRequestRepository helpRequestRepository;
    private final HelpRequestMapper helpRequestMapper;
    private final DispatchService dispatchService;
    private final AssignmentService assignmentService;
    private final Clock clock;

    @Transactional
    public HelpRequestResponse create(HelpRequestCreateRequest request) {
        Hub nearestHub = dispatchService.findNearestHub(request.getLatitude(), request.getLongitude());
        HelpRequest helpRequest = helpRequestMapper.toEntity(request, nearestHub);
        helpRequest.setCreatedAt(clock.instant());
        helpRequest = helpRequestRepository.save(helpRequest);
        dispatchService.open(helpRequest);

        dispatchService.offerToNextVolunteer(helpRequest.getId());

        helpRequest = getHelpRequest(helpRequest.getId());
        return helpRequestMapper.toResponse(helpRequest);
    }

    public List<HelpRequestResponse> findAll() {
        return helpRequestRepository.findAll().stream()
                .map(helpRequestMapper::toResponse)
                .toList();
    }

    public HelpRequestResponse findById(Long id) {
        return helpRequestMapper.toResponse(getHelpRequest(id));
    }

    @Transactional
    public HelpRequestResponse markCompleted(Long id) {
        HelpRequest helpRequest = getHelpRequest(id);

        if (helpRequest.getStatus() != RequestStatus.ASSIGNED) {
            throw new BusinessException("Only assigned requests can be marked as completed");
        }

        assignmentService.completeActiveAssignmentForRequest(helpRequest);
        helpRequest = getHelpRequest(id);
        return helpRequestMapper.toResponse(helpRequest);
    }

    HelpRequest getHelpRequest(Long id) {
        return helpRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Request", id));
    }
}
