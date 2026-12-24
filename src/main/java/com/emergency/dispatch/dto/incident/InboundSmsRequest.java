package com.emergency.dispatch.dto.incident;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** MOCK: a text message as a real SMS service would pass it on. */
public record InboundSmsRequest(@NotNull @Pattern(regexp = "^\\d{10}$") String from,
                                @NotBlank @Size(max = 1000) String body) {
}
