package com.emergency.dispatch.dto.incident;

import com.emergency.dispatch.entity.enums.Language;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;

/** All fields are optional. Without a location, the search for a volunteer waits until one is shared. */
public record RaiseIncidentRequest(@Valid LocationRequest location,
                                   @Pattern(regexp = "^\\d{10}$") String reporterPhone,
                                   Language language) {
}
