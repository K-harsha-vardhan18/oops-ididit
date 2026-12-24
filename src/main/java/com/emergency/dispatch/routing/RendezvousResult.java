package com.emergency.dispatch.routing;

import java.util.List;

/**
 * @param waitOption    ambulance comes to the victim; null if no road route exists
 * @param meet          best Meet option even if it is not suggested; null if it cannot be calculated
 * @param direct        comparison only, never an instruction; null if it cannot be calculated
 * @param meetSuggested true only if every rule in milestone M3 holds
 * @param reasons       every rule that failed; empty when Meet is suggested
 */
public record RendezvousResult(CareOption waitOption,
                               CareOption meet,
                               CareOption direct,
                               boolean meetSuggested,
                               List<NotSuggestedReason> reasons) {
}
