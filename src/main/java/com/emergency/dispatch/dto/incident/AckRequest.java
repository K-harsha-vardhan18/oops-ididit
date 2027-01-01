package com.emergency.dispatch.dto.incident;

import jakarta.validation.constraints.NotNull;

public record AckRequest(@NotNull Long noticeId) {
}
