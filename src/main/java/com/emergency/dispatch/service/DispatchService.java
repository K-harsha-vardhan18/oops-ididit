package com.emergency.dispatch.service;

import com.emergency.dispatch.config.DispatchConstants;
import com.emergency.dispatch.config.DispatchProperties;
import com.emergency.dispatch.entity.Assignment;
import com.emergency.dispatch.entity.HelpRequest;
import com.emergency.dispatch.entity.Hub;
import com.emergency.dispatch.entity.Volunteer;
import com.emergency.dispatch.entity.enums.AssignmentStatus;
import com.emergency.dispatch.entity.enums.NoticeKind;
import com.emergency.dispatch.entity.enums.RequestStatus;
import com.emergency.dispatch.entity.enums.SearchType;
import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.entity.enums.VolunteerStatus;
import com.emergency.dispatch.exception.BusinessException;
import com.emergency.dispatch.exception.ErrorCodes;
import com.emergency.dispatch.exception.ResourceNotFoundException;
import com.emergency.dispatch.repository.AssignmentRepository;
import com.emergency.dispatch.repository.HelpRequestRepository;
import com.emergency.dispatch.repository.HubRepository;
import com.emergency.dispatch.repository.VolunteerCandidate;
import com.emergency.dispatch.repository.VolunteerRepository;
import com.emergency.dispatch.routing.AmbulanceBase;
import com.emergency.dispatch.routing.GeoPoint;
import com.emergency.dispatch.routing.MapDataService;
import com.emergency.dispatch.routing.TravelTimeService;
import com.emergency.dispatch.routing.VehicleType;
import com.emergency.dispatch.service.VolunteerPicker.Choice;
import com.emergency.dispatch.util.HaversineUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The dispatch engine: who is asked to help, and what happens to each offer.
 * The rules are in section 3 of docs/INTERFACES.md.
 *
 * <p>Locking: every change locks the incident row first, then at most one volunteer row, and never a
 * second incident. Only {@link #finish} changes two volunteers, which is safe because nobody who holds one
 * waits for another. That order prevents two winners for one offer, and deadlocks. Work on other
 * incidents is therefore started by events after the change is saved (see {@link DispatchTriggers}).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DispatchService {

    private static final Set<AssignmentStatus> WAITING = Set.of(AssignmentStatus.ASSIGNED);
    private static final Set<AssignmentStatus> ACCEPTED = Set.of(AssignmentStatus.ACCEPTED);

    /** An incident may need its next volunteer, in either search. */
    public record SearchNeeded(Long incidentId) {
    }

    /** A volunteer can be asked again, so incidents nobody accepted get another chance. */
    public record VolunteerAvailable(Long volunteerId) {
    }

    private final HubRepository hubRepository;
    private final AssignmentRepository assignmentRepository;
    private final VolunteerRepository volunteerRepository;
    private final HelpRequestRepository helpRequestRepository;
    private final VolunteerPicker volunteerPicker;
    private final TravelTimeService travelTimeService;
    private final MapDataService mapDataService;
    private final NoticeService noticeService;
    private final SmsService smsService;
    private final DispatchProperties properties;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    // ---- Hubs and ambulance bases ----

    public Hub findNearestHub(double latitude, double longitude) {
        return rankHubsByDistance(latitude, longitude).stream()
                .findFirst()
                .orElseThrow(() -> new BusinessException("No hubs available for dispatch"));
    }

    public List<Hub> rankHubsByDistance(double latitude, double longitude) {
        return hubRepository.findAll().stream()
                .sorted(Comparator.comparingDouble(hub -> HaversineUtil.distanceInKm(
                        latitude, longitude, hub.getLatitude(), hub.getLongitude())))
                .toList();
    }

    /**
     * The base with the shortest drive to the crash. If the map knows no road from any base, the
     * nearest one in a straight line, so that an incident is never left without an ambulance.
     */
    private Optional<AmbulanceBase> chooseAmbulanceBase(GeoPoint crash) {
        List<AmbulanceBase> bases = mapDataService.roadMap().ambulanceBases();
        Map<String, Double> minutes = new HashMap<>();
        for (AmbulanceBase base : bases) {
            travelTimeService.route(base.location(), crash, VehicleType.AMBULANCE)
                    .ifPresent(route -> minutes.put(base.id(), route.minutes()));
        }
        return bases.stream().min(Comparator
                .comparingDouble((AmbulanceBase base) -> minutes.getOrDefault(base.id(), Double.MAX_VALUE))
                .thenComparingDouble(base -> HaversineUtil.distanceInKm(crash.latitude(), crash.longitude(),
                        base.location().latitude(), base.location().longitude())));
    }

    public Optional<AmbulanceBase> ambulanceBase(HelpRequest incident) {
        return volunteerPicker.ambulanceBase(incident);
    }

    // ---- Starting and locating an incident ----

    /** Call once for a new, saved incident: sends the first notice and picks the ambulance. */
    @Transactional
    public void open(HelpRequest incident) {
        locationOf(incident).ifPresent(crash -> assignNearest(incident, crash));
        noticeService.publishStay(incident, NoticeKind.INSTRUCTION, "notice.stay");
        events.publishEvent(new SearchNeeded(incident.getId()));
    }

    /**
     * The first location starts the search. A later, different one tells everyone and goes back to Stay, and
     * so does the first one if a volunteer has already accepted ("I can help" works without a location).
     */
    @Transactional
    public void changeLocation(Long incidentId, GeoPoint crash) {
        HelpRequest incident = lockOpenIncident(incidentId);
        Optional<GeoPoint> previous = locationOf(incident);
        if (previous.equals(Optional.of(crash))) {
            return;
        }
        incident.setLatitude(crash.latitude());
        incident.setLongitude(crash.longitude());
        assignNearest(incident, crash);
        List<Assignment> accepted = assignmentRepository.findByRequestIdAndStatusIn(incidentId, ACCEPTED);
        if (previous.isPresent() || !accepted.isEmpty()) {
            // Meet needs a volunteer who is at the right place, so they must arrive again.
            accepted.forEach(offer -> offer.setArrivedAt(null));
            noticeService.publishStay(incident, NoticeKind.INCIDENT_CHANGED, "notice.locationChanged");
        }
        linkSearches(incident);
        events.publishEvent(new SearchNeeded(incidentId));
    }

    private void assignNearest(HelpRequest incident, GeoPoint crash) {
        incident.setHub(rankHubsByDistance(crash.latitude(), crash.longitude()).stream().findFirst().orElse(null));
        incident.setAmbulanceBaseId(chooseAmbulanceBase(crash).map(AmbulanceBase::id).orElse(null));
    }

    // ---- Searching for volunteers ----

    /** Asks the nearest volunteer, in the caller's transaction. The events do the rest after it is saved. */
    @Transactional
    public void offerToNextVolunteer(Long requestId) {
        search(requestId, SearchType.NEAREST, null);
    }

    /**
     * Makes the next offer of one search. Does nothing if that search is filled or has a waiting offer.
     *
     * @param newlyFreeVolunteerId may be asked again without waiting, or null
     * @return false if the chosen volunteer was taken by another incident meanwhile. Call it again in a new
     *         transaction then: locking a second volunteer in this one could cause a deadlock.
     */
    @Transactional
    public boolean search(Long requestId, SearchType search, Long newlyFreeVolunteerId) {
        HelpRequest incident = lockIncident(requestId);
        Optional<GeoPoint> crash = locationOf(incident);
        if (isClosed(incident) || crash.isEmpty()) {
            return true;
        }
        List<Assignment> offers = assignmentRepository.findByRequestId(requestId);
        List<VolunteerCandidate> pool = volunteerPicker.pool(offers);
        boolean nobodyAccepted = offers.stream().noneMatch(offer -> offer.getStatus() == AssignmentStatus.ACCEPTED);
        if (nobodyAccepted && incident.getNoVolunteerSince() == null && volunteerPicker.everyoneWasAsked(offers, pool)) {
            incident.setNoVolunteerSince(clock.instant());
        }

        if (isOpen(search, offers)) {
            Choice choice = volunteerPicker.choose(search, incident, crash.get(), offers, pool, newlyFreeVolunteerId);
            if (choice.next().isPresent()) {
                Volunteer volunteer = volunteerRepository.findByIdForUpdate(choice.next().get()).orElse(null);
                if (volunteer == null || !isFree(volunteer, DispatchConstants.ACTIVE_ASSIGNMENT_STATUSES)) {
                    return false;
                }
                Choice others = isOpen(search.other(), offers) ? volunteerPicker.choose(
                        search.other(), incident, crash.get(), offers, pool, newlyFreeVolunteerId) : null;
                boolean forBoth = others != null && others.next().equals(choice.next());
                if (choice.newRound()) {
                    incident.startRound(search, clock.instant());
                }
                if (forBoth && others.newRound()) {
                    incident.startRound(search.other(), clock.instant());
                }
                if (nobodyAccepted) {
                    incident.setStatus(RequestStatus.CREATED);
                }
                createOffer(incident, volunteer, false, forBoth || search == SearchType.NEAREST,
                        forBoth || search == SearchType.DRIVER);
                return true;
            }
        }
        if (offers.stream().noneMatch(DispatchService::isActive)) {
            incident.setStatus(RequestStatus.UNASSIGNED);
        }
        return true;
    }

    /** True if nobody has accepted for this search and nobody is being asked. */
    private static boolean isOpen(SearchType search, List<Assignment> offers) {
        return offers.stream().noneMatch(offer -> isActive(offer) && offer.isFor(search));
    }

    private static boolean isActive(Assignment offer) {
        return DispatchConstants.ACTIVE_ASSIGNMENT_STATUSES.contains(offer.getStatus());
    }

    /**
     * Applies the rules that link the two searches. Call it after someone accepted or left, or the place
     * changed. Changes only offers, so it locks no volunteer.
     */
    private void linkSearches(HelpRequest incident) {
        Optional<GeoPoint> crash = locationOf(incident);
        if (crash.isEmpty()) {
            return;
        }
        List<Assignment> accepted = assignmentRepository.findByRequestIdAndStatusIn(incident.getId(), ACCEPTED);
        if (accepted.stream().noneMatch(Assignment::isForDriver)) {
            // Someone who has accepted already and can drive: nobody else needs to be asked.
            accepted.stream()
                    .filter(offer -> volunteerPicker.canDrive(offer.getVolunteer(), incident, crash.get()))
                    .min(Comparator.comparing(offer -> volunteerPicker.driveMinutes(offer.getVolunteer(), crash.get())))
                    .ifPresent(offer -> offer.setForDriver(true));
        }
        boolean nearestFilled = accepted.stream().anyMatch(Assignment::isForNearest);
        Optional<Assignment> driver = accepted.stream().filter(Assignment::isForDriver).findFirst();
        for (Assignment waiting : assignmentRepository.findByRequestIdAndStatusIn(incident.getId(), WAITING)) {
            // Whoever tapped "I can help" may be at the crash already, so their driving time says nothing.
            boolean sooner = waiting.isSelfRequested() || driver.isEmpty()
                    || volunteerPicker.driveMinutes(waiting.getVolunteer(), crash.get())
                    < volunteerPicker.driveMinutes(driver.get().getVolunteer(), crash.get());
            keepOnlyFor(waiting, waiting.isForNearest() && !nearestFilled && sooner,
                    waiting.isForDriver() && driver.isEmpty()
                            && volunteerPicker.canDrive(waiting.getVolunteer(), incident, crash.get()));
        }
    }

    /** A withdrawn offer keeps its searches, so that a late accept can say why it is refused. */
    private void keepOnlyFor(Assignment waiting, boolean nearest, boolean driver) {
        if (nearest || driver) {
            waiting.setForNearest(nearest);
            waiting.setForDriver(driver);
        } else {
            close(waiting, AssignmentStatus.CANCELLED);
        }
    }

    /** Before Meet is sent: from now on nobody else can become the driver. */
    @Transactional
    public void appointDriver(Assignment offer) {
        offer.setForDriver(true);
        linkSearches(offer.getRequest());
    }

    private void createOffer(HelpRequest incident, Volunteer volunteer, boolean selfRequested,
                             boolean forNearest, boolean forDriver) {
        Instant now = clock.instant();
        Assignment offer = assignmentRepository.save(Assignment.builder()
                .request(incident)
                .volunteer(volunteer)
                .status(AssignmentStatus.ASSIGNED)
                .assignedAt(now)
                .expiresAt(now.plus(properties.offerTimeout()))
                .selfRequested(selfRequested)
                .forNearest(forNearest)
                .forDriver(forDriver)
                .build());
        smsService.sendOffer(offer);
    }

    /**
     * "I can help" on the reporter page. Does nothing, silently, if the number does not belong to a
     * volunteer who may be asked. The incident status is left alone, so the reporter page does not say
     * whether the number was registered. Someone who measures the time could still guess it.
     */
    @Transactional
    public void offerToPhoneOwner(Long incidentId, String phoneNumber) {
        HelpRequest incident = lockIncident(incidentId);
        if (isClosed(incident) || assignmentRepository.findByRequestIdAndStatusIn(incidentId, ACCEPTED).stream()
                .anyMatch(Assignment::isForNearest)) {
            return;
        }
        // Chosen before locking, because only one volunteer may be locked.
        Optional<Volunteer> volunteer = volunteerRepository.findVerifiedAvailableIdsByPhone(phoneNumber).stream()
                .filter(id -> !assignmentRepository.existsByVolunteerIdAndStatusIn(id, ACCEPTED)
                        && !hasAskedThemselves(incidentId, id))
                .findFirst()
                .flatMap(volunteerRepository::findByIdForUpdate);
        if (volunteer.isPresent() && isFree(volunteer.get(), ACCEPTED)) {
            // Someone who was asked for both searches is still asked as a driver.
            assignmentRepository.findByRequestIdAndStatusIn(incidentId, WAITING).stream()
                    .filter(Assignment::isForNearest)
                    .forEach(waiting -> keepOnlyFor(waiting, false, waiting.isForDriver()));
            createOffer(incident, volunteer.get(), true, true, false);
        }
    }

    /**
     * True if this volunteer is being asked right now or has used "I can help" here before. Without this
     * limit, repeated taps would flood one phone and keep everyone else from being asked.
     */
    private boolean hasAskedThemselves(Long incidentId, Long volunteerId) {
        return assignmentRepository.findByRequestId(incidentId).stream()
                .filter(offer -> offer.getVolunteer().getId().equals(volunteerId))
                .anyMatch(offer -> offer.isSelfRequested() || offer.getStatus() == AssignmentStatus.ASSIGNED);
    }

    private boolean isFree(Volunteer volunteer, Set<AssignmentStatus> notWhile) {
        return volunteer.isVerified()
                && volunteer.getStatus() == VolunteerStatus.AVAILABLE
                && volunteer.getLatitude() != null
                && volunteer.getLongitude() != null
                && !assignmentRepository.existsByVolunteerIdAndStatusIn(volunteer.getId(), notWhile);
    }

    // ---- What a volunteer does with an offer ----

    @Transactional
    public Assignment accept(Long offerId) {
        Assignment offer = lockIncidentAndGetOffer(offerId);
        HelpRequest incident = offer.getRequest();
        requireOpen(incident);
        boolean outOfTime = offer.getStatus() == AssignmentStatus.ASSIGNED
                && offer.getExpiresAt() != null && !clock.instant().isBefore(offer.getExpiresAt());
        if (outOfTime || offer.getStatus() == AssignmentStatus.EXPIRED) {
            throw offerExpired();
        }
        List<Assignment> accepted = assignmentRepository.findByRequestIdAndStatusIn(incident.getId(), ACCEPTED);
        boolean asNearest = offer.isForNearest() && accepted.stream().noneMatch(Assignment::isForNearest);
        boolean asDriver = offer.isForDriver() && accepted.stream().noneMatch(Assignment::isForDriver);
        if (offer.getStatus() != AssignmentStatus.ACCEPTED && !asNearest && !asDriver) {
            throw conflict("Another volunteer has accepted", ErrorCodes.OFFER_TAKEN);
        }
        if (offer.getStatus() != AssignmentStatus.ASSIGNED) {
            throw offerClosed();
        }
        Volunteer volunteer = volunteerRepository.findByIdForUpdate(offer.getVolunteer().getId()).orElseThrow();
        // An admin may have changed the volunteer since the offer was sent.
        asDriver = asDriver && volunteer.getTier() == Tier.TRANSPORTER;
        if (!isFree(volunteer, ACCEPTED) || !asNearest && !asDriver) {
            throw conflict("Volunteer is no longer available", ErrorCodes.OFFER_CLOSED);
        }

        offer.setStatus(AssignmentStatus.ACCEPTED);
        offer.setAcceptedAt(clock.instant());
        offer.setForNearest(asNearest);
        offer.setForDriver(asDriver);
        volunteer.setStatus(VolunteerStatus.BUSY);
        incident.setStatus(RequestStatus.ASSIGNED);
        incident.setNoVolunteerSince(null);
        linkSearches(incident);
        return offer;
    }

    @Transactional
    public Assignment reject(Long offerId) {
        Assignment offer = lockIncidentAndGetOffer(offerId);
        requireOpen(offer.getRequest());
        if (offer.getStatus() == AssignmentStatus.EXPIRED) {
            throw offerExpired();
        }
        if (offer.getStatus() != AssignmentStatus.ASSIGNED) {
            throw offerClosed();
        }
        close(offer, AssignmentStatus.REJECTED);
        events.publishEvent(new SearchNeeded(offer.getRequest().getId()));
        return offer;
    }

    /** Called by the repeated job for offers that ran out of time. */
    @Transactional
    public void expire(Long offerId) {
        Assignment offer = lockIncidentAndGetOffer(offerId);
        // Check again now that the incident is locked: the volunteer may have just answered.
        if (offer.getStatus() != AssignmentStatus.ASSIGNED || clock.instant().isBefore(offer.getExpiresAt())) {
            return;
        }
        close(offer, AssignmentStatus.EXPIRED);
        events.publishEvent(new SearchNeeded(offer.getRequest().getId()));
    }

    @Transactional
    public void markArrived(Long offerId) {
        Assignment offer = lockAcceptedOffer(offerId);
        if (offer.getArrivedAt() == null) {
            offer.setArrivedAt(clock.instant());
        }
    }

    /**
     * The volunteer cannot continue: tell everyone, go back to Stay and look for someone else. A second
     * volunteer stays, and only the searches that are now open start again.
     */
    @Transactional
    public void cancelByVolunteer(Long offerId) {
        Assignment offer = lockAcceptedOffer(offerId);
        HelpRequest incident = offer.getRequest();
        close(offer, AssignmentStatus.CANCELLED);
        if (!assignmentRepository.existsByRequestIdAndStatusIn(incident.getId(), ACCEPTED)) {
            incident.setStatus(RequestStatus.CREATED);
        }
        linkSearches(incident);
        noticeService.publishStay(incident, NoticeKind.INCIDENT_CHANGED, "notice.volunteerChanged");
        events.publishEvent(new SearchNeeded(incident.getId()));
        release(offer.getVolunteer());
    }

    /**
     * The volunteer handed the victim over. This finishes the incident. After Meet was sent, only the driver
     * is with the victim, so the other volunteer cannot know.
     */
    @Transactional
    public Assignment completeByVolunteer(Long offerId) {
        Assignment offer = lockAcceptedOffer(offerId);
        if (!offer.isForDriver() && noticeService.isMeet(offer.getRequest().getId())) {
            throw conflict("Only the driver can finish this now", ErrorCodes.NOT_THE_DRIVER);
        }
        finish(offer.getRequest(), RequestStatus.COMPLETED);
        return offer;
    }

    // ---- Closing an incident ----

    @Transactional
    public void completeIncident(Long incidentId) {
        finish(lockOpenIncident(incidentId), RequestStatus.COMPLETED);
    }

    @Transactional
    public void cancelIncident(Long incidentId, String reason) {
        HelpRequest incident = lockOpenIncident(incidentId);
        incident.setCancelReason(reason);
        // Before the offer closes, so that the accepted volunteer still gets the message.
        noticeService.publishStay(incident, NoticeKind.CANCELLED, "notice.cancelled");
        finish(incident, RequestStatus.CANCELLED);
    }

    private void finish(HelpRequest incident, RequestStatus status) {
        Instant now = clock.instant();
        incident.setStatus(status);
        incident.setClosedAt(now);
        for (Assignment offer : assignmentRepository.findByRequestIdAndStatusIn(
                incident.getId(), DispatchConstants.ACTIVE_ASSIGNMENT_STATUSES)) {
            boolean helped = offer.getStatus() == AssignmentStatus.ACCEPTED;
            close(offer, helped && status == RequestStatus.COMPLETED
                    ? AssignmentStatus.COMPLETED : AssignmentStatus.CANCELLED, now);
            if (helped) {
                release(offer.getVolunteer());
            }
        }
    }

    private void close(Assignment offer, AssignmentStatus status) {
        close(offer, status, clock.instant());
    }

    private static void close(Assignment offer, AssignmentStatus status, Instant now) {
        offer.setStatus(status);
        offer.setClosedAt(now);
    }

    private void release(Volunteer volunteer) {
        // An admin may have set them inactive meanwhile; keep that.
        if (volunteer.getStatus() == VolunteerStatus.BUSY) {
            volunteer.setStatus(VolunteerStatus.AVAILABLE);
        }
        events.publishEvent(new VolunteerAvailable(volunteer.getId()));
    }

    // ---- Locks and checks, also used by IncidentService ----

    /** Locks the incident until the current transaction ends. */
    @Transactional
    public HelpRequest lockIncident(Long incidentId) {
        return helpRequestRepository.findByIdForUpdate(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Request", incidentId));
    }

    @Transactional
    public HelpRequest lockOpenIncident(Long incidentId) {
        HelpRequest incident = lockIncident(incidentId);
        requireOpen(incident);
        return incident;
    }

    /** Locks the incident and returns the offer, or fails if this volunteer is not helping with it. */
    @Transactional
    public Assignment lockAcceptedOffer(Long offerId) {
        Assignment offer = lockIncidentAndGetOffer(offerId);
        requireOpen(offer.getRequest());
        if (offer.getStatus() != AssignmentStatus.ACCEPTED) {
            throw offerClosed();
        }
        return offer;
    }

    /** Like {@link #lockAcceptedOffer}, but also for the volunteer who was helping when the incident was cancelled. */
    @Transactional
    public Assignment lockOfferWithNotices(Long offerId) {
        Assignment offer = lockIncidentAndGetOffer(offerId);
        if (!offer.getsNotices()) {
            requireOpen(offer.getRequest());
            throw offerClosed();
        }
        return offer;
    }

    /** The offer is read only after the lock is held, so its status is up to date. */
    private Assignment lockIncidentAndGetOffer(Long offerId) {
        Long incidentId = assignmentRepository.findRequestIdById(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment", offerId));
        lockIncident(incidentId);
        return assignmentRepository.findById(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment", offerId));
    }

    public static boolean isClosed(HelpRequest incident) {
        return incident.getStatus() == RequestStatus.COMPLETED || incident.getStatus() == RequestStatus.CANCELLED;
    }

    public static Optional<GeoPoint> locationOf(HelpRequest incident) {
        return incident.getLatitude() == null || incident.getLongitude() == null
                ? Optional.empty()
                : Optional.of(new GeoPoint(incident.getLatitude(), incident.getLongitude()));
    }

    private static void requireOpen(HelpRequest incident) {
        if (isClosed(incident)) {
            throw conflict("This incident is closed", ErrorCodes.INCIDENT_CLOSED);
        }
    }

    private static BusinessException offerExpired() {
        return conflict("This offer has expired", ErrorCodes.OFFER_EXPIRED);
    }

    private static BusinessException offerClosed() {
        return conflict("This offer is not open for that action", ErrorCodes.OFFER_CLOSED);
    }

    private static BusinessException conflict(String message, String code) {
        return new BusinessException(message, HttpStatus.CONFLICT, code);
    }
}
