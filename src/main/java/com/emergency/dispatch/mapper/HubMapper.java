package com.emergency.dispatch.mapper;

import com.emergency.dispatch.dto.hub.HubRequest;
import com.emergency.dispatch.dto.hub.HubResponse;
import com.emergency.dispatch.entity.Hub;
import org.springframework.stereotype.Component;

@Component
public class HubMapper {

    public Hub toEntity(HubRequest request) {
        return Hub.builder()
                .name(request.getName())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .build();
    }

    public void updateEntity(Hub hub, HubRequest request) {
        hub.setName(request.getName());
        hub.setLatitude(request.getLatitude());
        hub.setLongitude(request.getLongitude());
    }

    public HubResponse toResponse(Hub hub) {
        return HubResponse.builder()
                .id(hub.getId())
                .name(hub.getName())
                .latitude(hub.getLatitude())
                .longitude(hub.getLongitude())
                .build();
    }
}
