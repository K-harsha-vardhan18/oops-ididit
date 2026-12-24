package com.emergency.dispatch.dto.incident;

import java.util.List;

/** What the console has just shown on screen. */
public record SeenRequest(List<Long> answerIds, boolean victimWorse) {
}
