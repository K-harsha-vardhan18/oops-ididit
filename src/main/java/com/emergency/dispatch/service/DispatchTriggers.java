package com.emergency.dispatch.service;

import com.emergency.dispatch.entity.enums.SearchType;
import com.emergency.dispatch.repository.AssignmentRepository;
import com.emergency.dispatch.repository.HelpRequestRepository;
import com.emergency.dispatch.service.DispatchService.SearchNeeded;
import com.emergency.dispatch.service.DispatchService.VolunteerAvailable;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.util.List;
import java.util.function.Predicate;

/**
 * Starts the dispatch engine: after a change has been saved, and repeatedly for offers that ran out.
 * Each incident is handled in its own transaction, so a problem with one never blocks another, and a
 * failed search never undoes the report of an accident.
 */
@Slf4j
@Component
public class DispatchTriggers {

    private static final int MAX_TRIES = 10;

    private final DispatchService dispatchService;
    private final HelpRequestRepository helpRequestRepository;
    private final AssignmentRepository assignmentRepository;
    private final Clock clock;
    private final TransactionTemplate newTransaction;

    public DispatchTriggers(DispatchService dispatchService, HelpRequestRepository helpRequestRepository,
                            AssignmentRepository assignmentRepository, Clock clock,
                            PlatformTransactionManager transactionManager) {
        this.dispatchService = dispatchService;
        this.helpRequestRepository = helpRequestRepository;
        this.assignmentRepository = assignmentRepository;
        this.clock = clock;
        this.newTransaction = new TransactionTemplate(transactionManager);
        this.newTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @TransactionalEventListener
    public void onSearchNeeded(SearchNeeded event) {
        search(List.of(event.incidentId()), null);
    }

    /** Incidents that still need someone get another chance. */
    @TransactionalEventListener
    public void onVolunteerAvailable(VolunteerAvailable event) {
        search(newTransaction.execute(status -> helpRequestRepository.findIdsWithOpenSearch()), event.volunteerId());
    }

    /**
     * Expires late offers. Then looks at every open incident that still needs someone: a volunteer may be free who was
     * busy before, or it may be time to ask again those who did not answer. dispatch.max-asks ends this.
     */
    @Scheduled(fixedDelayString = "${dispatch.offer-check-interval:1s}",
            initialDelayString = "${dispatch.offer-check-interval:1s}")
    public void checkOffers() {
        forEach("expire offer", assignmentRepository.findLateOfferIds(clock.instant()), id -> {
            dispatchService.expire(id);
            return true;
        });
        search(helpRequestRepository.findIdsWithOpenSearch(), null);
    }

    /** Runs both searches, each in its own transaction, so that two volunteers are never locked together. */
    private void search(List<Long> incidentIds, Long newlyFreeVolunteerId) {
        for (Long id : incidentIds) {
            for (SearchType type : SearchType.values()) {
                forEach("search", List.of(id), incidentId -> dispatchService.search(incidentId, type, newlyFreeVolunteerId));
            }
        }
    }

    private void forEach(String what, List<Long> ids, Predicate<Long> action) {
        for (Long id : ids) {
            try {
                // False means that someone else was faster. The limit is only a safeguard.
                for (int tries = 0; tries < MAX_TRIES; tries++) {
                    if (Boolean.TRUE.equals(newTransaction.execute(status -> action.test(id)))) {
                        break;
                    }
                }
            } catch (RuntimeException ex) {
                // The next check tries again.
                log.warn("Could not {} for id {}: {}", what, id, ex.getClass().getSimpleName(), ex);
            }
        }
    }
}
