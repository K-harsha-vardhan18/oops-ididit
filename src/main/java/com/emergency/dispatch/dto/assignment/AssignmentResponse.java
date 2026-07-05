package com.emergency.dispatch.dto.assignment;

import com.emergency.dispatch.entity.enums.AssignmentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssignmentResponse {

    private Long id;
    private Long requestId;
    private Long volunteerId;
    private String volunteerName;
    private AssignmentStatus status;
    private Instant assignedAt;
}
