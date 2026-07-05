package com.emergency.dispatch.mapper;

import com.emergency.dispatch.dto.assignment.AssignmentAcceptResponse;
import com.emergency.dispatch.dto.assignment.AssignmentResponse;
import com.emergency.dispatch.entity.Assignment;
import org.springframework.stereotype.Component;

@Component
public class AssignmentMapper {

    public AssignmentResponse toResponse(Assignment assignment) {
        return AssignmentResponse.builder()
                .id(assignment.getId())
                .requestId(assignment.getRequest().getId())
                .volunteerId(assignment.getVolunteer().getId())
                .volunteerName(assignment.getVolunteer().getName())
                .status(assignment.getStatus())
                .assignedAt(assignment.getAssignedAt())
                .build();
    }

    public AssignmentAcceptResponse toAcceptResponse(Assignment assignment) {
        return AssignmentAcceptResponse.builder()
                .id(assignment.getId())
                .requestId(assignment.getRequest().getId())
                .volunteerId(assignment.getVolunteer().getId())
                .status(assignment.getStatus())
                .assignedAt(assignment.getAssignedAt())
                .latitude(assignment.getRequest().getLatitude())
                .longitude(assignment.getRequest().getLongitude())
                .requestType(assignment.getRequest().getRequestType())
                .urgency(assignment.getRequest().getUrgency())
                .build();
    }
}
