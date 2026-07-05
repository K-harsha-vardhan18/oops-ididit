package com.emergency.dispatch.service;

import com.emergency.dispatch.dto.assignment.AssignmentAcceptResponse;
import com.emergency.dispatch.dto.assignment.AssignmentResponse;
import com.emergency.dispatch.entity.Assignment;
import com.emergency.dispatch.entity.HelpRequest;
import com.emergency.dispatch.entity.Volunteer;
import com.emergency.dispatch.entity.enums.AssignmentStatus;
import com.emergency.dispatch.entity.enums.RequestStatus;
import com.emergency.dispatch.entity.enums.VolunteerStatus;
import com.emergency.dispatch.exception.BusinessException;
import com.emergency.dispatch.exception.ResourceNotFoundException;
import com.emergency.dispatch.mapper.AssignmentMapper;
import com.emergency.dispatch.repository.AssignmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final AssignmentMapper assignmentMapper;
    private final DispatchService dispatchService;

    public List<AssignmentResponse> findAll() {
        return assignmentRepository.findAll().stream()
                .map(assignmentMapper::toResponse)
                .toList();
    }

    public AssignmentResponse findById(Long id) {
        return assignmentMapper.toResponse(getAssignment(id));
    }

    @Transactional
    public AssignmentAcceptResponse accept(Long id) {
        Assignment assignment = getAssignment(id);

        if (assignment.getStatus() != AssignmentStatus.ASSIGNED) {
            throw new BusinessException("Assignment is not pending acceptance", HttpStatus.CONFLICT);
        }

        Volunteer volunteer = assignment.getVolunteer();
        if (volunteer.getStatus() != VolunteerStatus.AVAILABLE) {
            throw new BusinessException("Volunteer is no longer available", HttpStatus.CONFLICT);
        }

        HelpRequest request = assignment.getRequest();
        if (request.getStatus() == RequestStatus.ASSIGNED) {
            throw new BusinessException("Request is already assigned", HttpStatus.CONFLICT);
        }

        assignment.setStatus(AssignmentStatus.ACCEPTED);
        volunteer.setStatus(VolunteerStatus.BUSY);
        request.setStatus(RequestStatus.ASSIGNED);

        assignmentRepository.save(assignment);

        return assignmentMapper.toAcceptResponse(assignment);
    }

    @Transactional
    public AssignmentResponse reject(Long id) {
        Assignment assignment = getAssignment(id);

        if (assignment.getStatus() != AssignmentStatus.ASSIGNED) {
            throw new BusinessException("Assignment is not pending acceptance", HttpStatus.CONFLICT);
        }

        assignment.setStatus(AssignmentStatus.REJECTED);
        assignmentRepository.save(assignment);

        dispatchService.offerToNextVolunteer(assignment.getRequest().getId());

        return assignmentMapper.toResponse(assignment);
    }

    @Transactional
    public AssignmentResponse complete(Long id) {
        Assignment assignment = getAssignment(id);
        completeAssignment(assignment);
        return assignmentMapper.toResponse(assignment);
    }

    @Transactional
    void completeActiveAssignmentForRequest(HelpRequest helpRequest) {
        Assignment assignment = assignmentRepository
                .findFirstByRequestIdAndStatusIn(helpRequest.getId(), Set.of(AssignmentStatus.ACCEPTED))
                .orElseThrow(() -> new BusinessException("No accepted assignment found for this request"));
        completeAssignment(assignment);
    }

    private void completeAssignment(Assignment assignment) {
        if (assignment.getStatus() != AssignmentStatus.ACCEPTED) {
            throw new BusinessException("Only accepted assignments can be completed", HttpStatus.CONFLICT);
        }

        assignment.setStatus(AssignmentStatus.COMPLETED);
        assignment.getVolunteer().setStatus(VolunteerStatus.AVAILABLE);
        assignment.getRequest().setStatus(RequestStatus.COMPLETED);

        assignmentRepository.save(assignment);
    }

    private Assignment getAssignment(Long id) {
        return assignmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment", id));
    }
}
