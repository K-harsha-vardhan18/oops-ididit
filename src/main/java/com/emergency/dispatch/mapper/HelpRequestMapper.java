package com.emergency.dispatch.mapper;

import com.emergency.dispatch.dto.request.HelpRequestCreateRequest;
import com.emergency.dispatch.dto.request.HelpRequestResponse;
import com.emergency.dispatch.entity.HelpRequest;
import com.emergency.dispatch.entity.Hub;
import com.emergency.dispatch.entity.enums.RequestStatus;
import org.springframework.stereotype.Component;

@Component
public class HelpRequestMapper {

    public HelpRequest toEntity(HelpRequestCreateRequest request, Hub nearestHub) {
        return HelpRequest.builder()
                .requestType(request.getRequestType())
                .urgency(request.getUrgency())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .hub(nearestHub)
                .status(RequestStatus.CREATED)
                .build();
    }

    public HelpRequestResponse toResponse(HelpRequest helpRequest) {
        return HelpRequestResponse.builder()
                .id(helpRequest.getId())
                .requestType(helpRequest.getRequestType())
                .urgency(helpRequest.getUrgency())
                .latitude(helpRequest.getLatitude())
                .longitude(helpRequest.getLongitude())
                .hubId(helpRequest.getHub() == null ? null : helpRequest.getHub().getId())
                .hubName(helpRequest.getHub() == null ? null : helpRequest.getHub().getName())
                .status(helpRequest.getStatus())
                .createdAt(helpRequest.getCreatedAt())
                .build();
    }
}
