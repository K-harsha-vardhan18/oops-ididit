package com.emergency.dispatch.dto.incident;

import com.emergency.dispatch.entity.enums.Language;
import com.emergency.dispatch.routing.AmbulanceBase;

import java.time.Instant;
import java.util.List;

/**
 * Everything the dispatcher sees about one incident.
 *
 * @param answers          every answer, oldest first
 * @param currentAnswers   the one answer that counts per question; a missing question is unanswered
 * @param offers           every offer, newest first
 * @param nearest          the waiting or accepted offer of the search for the nearest volunteer, or null
 * @param driver           the same for the search for a driver. Can be the same offer
 * @param meetDriver       who would be told to drive if Meet were sent now, or null
 * @param notices          newest first; the first one is current
 * @param spineInjuryAssumed always true
 */
public record IncidentDetail(IncidentSummary summary, String reporterPhone, Language reporterLanguage,
                             String reporterLinkPath, String ambulanceLinkPath, AmbulanceBase ambulanceBase,
                             List<AnswerView> answers, List<AnswerView> currentAnswers,
                             List<OfferView> offers, OfferView nearest, OfferView driver, OfferView meetDriver,
                             List<DispatcherNoticeView> notices, List<MeetBlocker> meetBlockers,
                             boolean spineInjuryAssumed, Instant victimWorseAt, String cancelReason,
                             Instant serverTime) {
}
