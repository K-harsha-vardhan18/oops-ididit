package com.emergency.dispatch.dto.assignment;

import com.emergency.dispatch.entity.enums.AssignmentStatus;
import com.emergency.dispatch.entity.enums.Speciality;
import com.emergency.dispatch.entity.enums.Urgency;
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
public class AssignmentAcceptResponse {

    private Long id;
    private Long requestId;
    private Long volunteerId;
    private AssignmentStatus status;
    private Instant assignedAt;
    private Double latitude;
    private Double longitude;
    private Speciality requestType;
    private Urgency urgency;
}
