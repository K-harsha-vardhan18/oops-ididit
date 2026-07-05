package com.emergency.dispatch.mapper;

import com.emergency.dispatch.dto.volunteer.VolunteerRequest;
import com.emergency.dispatch.dto.volunteer.VolunteerResponse;
import com.emergency.dispatch.dto.volunteer.VolunteerUpdateRequest;
import com.emergency.dispatch.entity.Hub;
import com.emergency.dispatch.entity.Volunteer;
import com.emergency.dispatch.entity.enums.VolunteerStatus;
import org.springframework.stereotype.Component;

import java.util.HashSet;

@Component
public class VolunteerMapper {

    public Volunteer toEntity(VolunteerRequest request, Hub hub) {
        return Volunteer.builder()
                .name(request.getName())
                .phoneNumber(request.getPhoneNumber())
                .hub(hub)
                .specialities(new HashSet<>(request.getSpecialities()))
                .status(VolunteerStatus.AVAILABLE)
                .build();
    }

    public void updateEntity(Volunteer volunteer, VolunteerUpdateRequest request, Hub hub) {
        volunteer.setName(request.getName());
        volunteer.setPhoneNumber(request.getPhoneNumber());
        volunteer.setStatus(request.getStatus());
        volunteer.setHub(hub);
        volunteer.setSpecialities(new HashSet<>(request.getSpecialities()));
    }

    public VolunteerResponse toResponse(Volunteer volunteer) {
        return VolunteerResponse.builder()
                .id(volunteer.getId())
                .name(volunteer.getName())
                .phoneNumber(volunteer.getPhoneNumber())
                .status(volunteer.getStatus())
                .specialities(volunteer.getSpecialities())
                .hubId(volunteer.getHub().getId())
                .hubName(volunteer.getHub().getName())
                .build();
    }
}
