package com.emergency.dispatch.service;

import com.emergency.dispatch.entity.enums.RequestStatus;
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
import java.util.function.Consumer;

/**
 * Starts the dispatch engine: after a change has been saved, and repeatedly for offers that ran out.
 * Each incident is handled in its own transaction, so a problem with one never blocks another, and a
 * failed search never undoes the report of an accident.
 */
@Slf4j
@Component
public class DispatchTriggers {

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
        forEach("search", List.of(event.incidentId()), dispatchService::offerToNextVolunteer);
    }

    /** Incidents nobody accepted get another chance, oldest first. */
    @TransactionalEventListener
    public void onVolunteerAvailable(VolunteerAvailable event) {
        List<Long> waiting = newTransaction.execute(status ->
                helpRequestRepository.findIdsByStatusOldestFirst(RequestStatus.UNASSIGNED));
        forEach("search", waiting, id -> dispatchService.offerToNextVolunteer(id, event.volunteerId()));
    }

    /**
     * Expires late offers. Then looks at every open incident that has no offer: someone may be free who was
     * busy before, or it may be time to ask again those who did not answer. dispatch.max-asks ends this.
     */
    @Scheduled(fixedDelayString = "${dispatch.offer-check-interval:1s}",
            initialDelayString = "${dispatch.offer-check-interval:1s}")
    public void checkOffers() {
        forEach("expire offer", assignmentRepository.findLateOfferIds(clock.instant()), dispatchService::expire);
        forEach("search", helpRequestRepository.findIdsWithoutActiveOffer(), dispatchService::offerToNextVolunteer);
    }

    private void forEach(String what, List<Long> ids, Consumer<Long> action) {
        for (Long id : ids) {
            try {
                newTransaction.executeWithoutResult(status -> action.accept(id));
            } catch (RuntimeException ex) {
                // The next check tries again.
                log.warn("Could not {} for id {}: {}", what, id, ex.getClass().getSimpleName(), ex);
            }
        }
    }
}
