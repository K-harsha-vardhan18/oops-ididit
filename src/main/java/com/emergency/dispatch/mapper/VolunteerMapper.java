package com.emergency.dispatch.mapper;

import com.emergency.dispatch.dto.volunteer.VolunteerRequest;
import com.emergency.dispatch.dto.volunteer.VolunteerResponse;
import com.emergency.dispatch.dto.volunteer.VolunteerUpdateRequest;
import com.emergency.dispatch.entity.Hub;
import com.emergency.dispatch.entity.Volunteer;
import com.emergency.dispatch.entity.enums.Language;
import com.emergency.dispatch.entity.enums.Tier;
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
                .tier(request.getTier() == null ? Tier.HELPER : request.getTier())
                .language(request.getLanguage() == null ? Language.EN : request.getLanguage())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .verified(request.isVerified())
                .phoneChecked(request.isPhoneChecked())
                .certificateChecked(request.isCertificateChecked())
                .licenceChecked(request.isLicenceChecked())
                .vehicleChecked(request.isVehicleChecked())
                .build();
    }

    public void updateEntity(Volunteer volunteer, VolunteerUpdateRequest request, Hub hub) {
        volunteer.setName(request.getName());
        volunteer.setPhoneNumber(request.getPhoneNumber());
        // Only the dispatch engine makes someone busy. An edit form opened earlier may still say so.
        if (request.getStatus() != VolunteerStatus.BUSY) {
            volunteer.setStatus(request.getStatus());
        }
        volunteer.setHub(hub);
        volunteer.setSpecialities(new HashSet<>(request.getSpecialities()));
        volunteer.setTier(request.getTier() == null ? Tier.HELPER : request.getTier());
        volunteer.setLanguage(request.getLanguage() == null ? Language.EN : request.getLanguage());
        volunteer.setLatitude(request.getLatitude());
        volunteer.setLongitude(request.getLongitude());
        volunteer.setVerified(request.isVerified());
        volunteer.setPhoneChecked(request.isPhoneChecked());
        volunteer.setCertificateChecked(request.isCertificateChecked());
        volunteer.setLicenceChecked(request.isLicenceChecked());
        volunteer.setVehicleChecked(request.isVehicleChecked());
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
                .tier(volunteer.getTier())
                .language(volunteer.getLanguage())
                .latitude(volunteer.getLatitude())
                .longitude(volunteer.getLongitude())
                .verified(volunteer.isVerified())
                .phoneChecked(volunteer.isPhoneChecked())
                .certificateChecked(volunteer.isCertificateChecked())
                .licenceChecked(volunteer.isLicenceChecked())
                .vehicleChecked(volunteer.isVehicleChecked())
                .build();
    }
}
