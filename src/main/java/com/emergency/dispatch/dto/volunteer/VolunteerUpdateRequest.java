package com.emergency.dispatch.dto.volunteer;

import com.emergency.dispatch.entity.enums.Speciality;
import com.emergency.dispatch.entity.enums.VolunteerStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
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
public class VolunteerUpdateRequest {

    @NotBlank
    private String name;

    @NotBlank
    @Pattern(regexp = "^\\d{10}$", message = "Phone number must be exactly 10 digits")
    private String phoneNumber;

    @NotNull
    private VolunteerStatus status;

    @NotNull
    private Long hubId;

    @NotEmpty
    private Set<Speciality> specialities;
}
