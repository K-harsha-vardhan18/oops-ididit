package com.emergency.dispatch.dto.incident;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** The reporter says they are a registered volunteer. */
public record HelpOfferRequest(@NotNull @Pattern(regexp = "^\\d{10}$") String phoneNumber) {
}
