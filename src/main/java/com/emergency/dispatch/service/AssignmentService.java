package com.emergency.dispatch.service;

import com.emergency.dispatch.dto.assignment.AssignmentAcceptResponse;
import com.emergency.dispatch.dto.assignment.AssignmentResponse;
import com.emergency.dispatch.entity.Assignment;
import com.emergency.dispatch.entity.HelpRequest;
import com.emergency.dispatch.exception.ResourceNotFoundException;
import com.emergency.dispatch.mapper.AssignmentMapper;
import com.emergency.dispatch.repository.AssignmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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
        return assignmentMapper.toAcceptResponse(dispatchService.accept(id));
    }

    @Transactional
    public AssignmentResponse reject(Long id) {
        return assignmentMapper.toResponse(dispatchService.reject(id));
    }

    @Transactional
    public AssignmentResponse complete(Long id) {
        return assignmentMapper.toResponse(dispatchService.completeByVolunteer(id));
    }

    @Transactional
    void completeActiveAssignmentForRequest(HelpRequest helpRequest) {
        dispatchService.completeIncident(helpRequest.getId());
    }

    private Assignment getAssignment(Long id) {
        return assignmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment", id));
    }
}
