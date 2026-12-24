package com.emergency.dispatch.dto.volunteer;

import jakarta.validation.constraints.Size;
import com.emergency.dispatch.entity.enums.Language;
import com.emergency.dispatch.entity.enums.Speciality;
import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.entity.enums.VolunteerStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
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
    @Size(max = 255)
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

    /** Optional. A volunteer without a position is never offered an incident. */
    @DecimalMin("-90.0")
    @DecimalMax("90.0")
    private Double latitude;

    @DecimalMin("-180.0")
    @DecimalMax("180.0")
    private Double longitude;

    /** Optional; HELPER if missing. */
    private Tier tier;

    /** Optional; EN if missing. */
    private Language language;

    private boolean verified;
    private boolean phoneChecked;
    private boolean certificateChecked;
    private boolean licenceChecked;
    private boolean vehicleChecked;
}
