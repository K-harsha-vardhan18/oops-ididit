package com.emergency.dispatch.dto.incident;

import jakarta.validation.constraints.Size;

public record CancelRequest(@Size(max = 200) String reason) {
}
