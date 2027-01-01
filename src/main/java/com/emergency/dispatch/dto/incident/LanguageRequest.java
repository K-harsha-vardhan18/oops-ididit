package com.emergency.dispatch.dto.incident;

import com.emergency.dispatch.entity.enums.Language;
import jakarta.validation.constraints.NotNull;

public record LanguageRequest(@NotNull Language language) {
}
