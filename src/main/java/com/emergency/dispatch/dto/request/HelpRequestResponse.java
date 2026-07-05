package com.emergency.dispatch.dto.request;

import com.emergency.dispatch.entity.enums.RequestStatus;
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
public class HelpRequestResponse {

    private Long id;
    private Speciality requestType;
    private Urgency urgency;
    private Double latitude;
    private Double longitude;
    private Long hubId;
    private String hubName;
    private RequestStatus status;
    private Instant createdAt;
}
