package com.emergency.dispatch.dto.incident;

import java.time.Instant;
import java.util.List;

/**
 * What the console has just shown on screen.
 *
 * @param victimWorseAt which "Victim is worse" report it showed; a newer one stays unseen. Optional
 */
public record SeenRequest(List<Long> answerIds, boolean victimWorse, Instant victimWorseAt) {
}
