package com.emergency.dispatch.dto.volunteer;

import com.emergency.dispatch.entity.enums.Language;
import com.emergency.dispatch.entity.enums.Speciality;
import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.entity.enums.VolunteerStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VolunteerResponse {

    private Long id;
    private String name;
    private String phoneNumber;
    private VolunteerStatus status;
    private Set<Speciality> specialities;
    private Long hubId;
    private String hubName;
    private Double latitude;
    private Double longitude;
    private Tier tier;
    private Language language;
    private boolean verified;
    private boolean phoneChecked;
    private boolean certificateChecked;
    private boolean licenceChecked;
    private boolean vehicleChecked;
}
