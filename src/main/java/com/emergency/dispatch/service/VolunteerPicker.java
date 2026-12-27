package com.emergency.dispatch.service;

import com.emergency.dispatch.config.DispatchProperties;
import com.emergency.dispatch.entity.Assignment;
import com.emergency.dispatch.entity.HelpRequest;
import com.emergency.dispatch.entity.Volunteer;
import com.emergency.dispatch.entity.enums.AssignmentStatus;
import com.emergency.dispatch.entity.enums.SearchType;
import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.repository.VolunteerCandidate;
import com.emergency.dispatch.repository.VolunteerRepository;
import com.emergency.dispatch.routing.AmbulanceBase;
import com.emergency.dispatch.routing.GeoPoint;
import com.emergency.dispatch.routing.MapDataService;
import com.emergency.dispatch.routing.Route;
import com.emergency.dispatch.routing.TravelTimeService;
import com.emergency.dispatch.routing.VehicleType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Decides who may be asked next, by the rules in section 3 of docs/INTERFACES.md. Changes nothing.
 * The caller holds the lock on the incident.
 */
@Component
@RequiredArgsConstructor
public class VolunteerPicker {

    private final VolunteerRepository volunteerRepository;
    private final TravelTimeService travelTimeService;
    private final MapDataService mapDataService;
    private final DispatchProperties properties;
    private final Clock clock;

    /**
     * @param inOrder  who may be asked now, first one first
     * @param newRound true if they are asked again after the pause
     */
    public record Choice(List<VolunteerCandidate> inOrder, boolean newRound) {

        private static final Choice NOBODY = new Choice(List.of(), false);

        public Optional<Long> next() {
            return inOrder.stream().map(VolunteerCandidate::id).findFirst();
        }
    }

    /** Everyone who may be asked about this incident at all, now or after the pause, whichever search it is. */
    public List<VolunteerCandidate> pool(List<Assignment> offers) {
        Map<Long, List<Assignment>> byVolunteer = offers.stream()
                .collect(Collectors.groupingBy(offer -> offer.getVolunteer().getId()));
        return volunteerRepository.findCandidates().stream()
                .filter(candidate -> mayBeAskedAtAll(byVolunteer.getOrDefault(candidate.id(), List.of())))
                .toList();
    }

    /**
     * Whom this search may ask now: everyone who has not had a turn yet. If there is nobody, and
     * dispatch.retry-after has passed since the search's last offer closed, everyone who did not answer.
     *
     * @param newlyFreeVolunteerId does not have to wait for the pause, or null
     */
    public Choice choose(SearchType search, HelpRequest incident, GeoPoint crash, List<Assignment> offers,
                         List<VolunteerCandidate> pool, Long newlyFreeVolunteerId) {
        Set<Long> hadTheirTurn = offers.stream()
                .filter(offer -> hadTheirTurn(offer, incident.roundSince(search)))
                .map(offer -> offer.getVolunteer().getId())
                .collect(Collectors.toSet());
        List<VolunteerCandidate> now = pool.stream()
                .filter(candidate -> candidate.id().equals(newlyFreeVolunteerId)
                        || !hadTheirTurn.contains(candidate.id()))
                .toList();
        List<VolunteerCandidate> inOrder = inOrder(search, incident, crash, offers, now);
        if (!inOrder.isEmpty()) {
            return new Choice(inOrder, false);
        }
        boolean pauseIsOver = lastClosed(search, offers)
                .filter(closed -> !clock.instant().isBefore(closed.plus(properties.retryAfter())))
                .isPresent();
        return pauseIsOver ? new Choice(inOrder(search, incident, crash, offers, pool), true) : Choice.NOBODY;
    }

    /** True once nobody is left who was never asked, and nobody is being asked for the first time. */
    public boolean everyoneWasAsked(List<Assignment> offers, List<VolunteerCandidate> pool) {
        Set<Long> letOneRunOut = offers.stream()
                .filter(offer -> offer.getStatus() == AssignmentStatus.EXPIRED)
                .map(offer -> offer.getVolunteer().getId())
                .collect(Collectors.toSet());
        return pool.stream().allMatch(candidate -> letOneRunOut.contains(candidate.id()))
                && offers.stream()
                .filter(offer -> offer.getStatus() == AssignmentStatus.ASSIGNED)
                .allMatch(offer -> letOneRunOut.contains(offer.getVolunteer().getId()));
    }

    /** True for a transporter who can reach the crash before the ambulance. */
    public boolean canDrive(Volunteer volunteer, HelpRequest incident, GeoPoint crash) {
        return volunteer.isVerified() && volunteer.getTier() == Tier.TRANSPORTER
                && beatsAmbulance(driveMinutes(volunteer, crash), ambulanceArrival(incident, crash));
    }

    /** Endless without a known position or road. */
    public double driveMinutes(Volunteer volunteer, GeoPoint crash) {
        return volunteer.getLatitude() == null || volunteer.getLongitude() == null ? Double.MAX_VALUE
                : driveMinutes(new GeoPoint(volunteer.getLatitude(), volunteer.getLongitude()), crash);
    }

    public Optional<AmbulanceBase> ambulanceBase(HelpRequest incident) {
        return mapDataService.roadMap().ambulanceBases().stream()
                .filter(base -> base.id().equals(incident.getAmbulanceBaseId()))
                .findFirst();
    }

    // ---- Parts ----

    private List<VolunteerCandidate> inOrder(SearchType search, HelpRequest incident, GeoPoint crash,
                                             List<Assignment> offers, List<VolunteerCandidate> candidates) {
        List<VolunteerCandidate> suitable = search == SearchType.NEAREST ? candidates
                : candidates.stream().filter(candidate -> candidate.tier() == Tier.TRANSPORTER).toList();
        if (suitable.isEmpty()) {
            return List.of();
        }
        Map<Long, Double> drive = new HashMap<>();
        for (VolunteerCandidate candidate : suitable) {
            drive.put(candidate.id(), driveMinutes(new GeoPoint(candidate.latitude(), candidate.longitude()), crash));
        }
        double ambulance = search == SearchType.DRIVER ? ambulanceArrival(incident, crash) : 0;
        Optional<Assignment> driver = offers.stream()
                .filter(offer -> offer.getStatus() == AssignmentStatus.ACCEPTED && offer.isForDriver())
                .findFirst();
        double driversDrive = driver.map(offer -> driveMinutes(offer.getVolunteer(), crash)).orElse(0.0);
        return suitable.stream()
                .filter(candidate -> search == SearchType.DRIVER
                        ? beatsAmbulance(drive.get(candidate.id()), ambulance)
                        : driver.isEmpty() || drive.get(candidate.id()) < driversDrive)
                .sorted(Comparator.comparing((VolunteerCandidate candidate) -> drive.get(candidate.id()))
                        .thenComparing(VolunteerCandidate::id))
                .toList();
    }

    private boolean beatsAmbulance(double drive, double ambulanceArrival) {
        return drive < Double.MAX_VALUE && properties.timings().volunteerResponseDelay() + drive < ambulanceArrival;
    }

    private double ambulanceArrival(HelpRequest incident, GeoPoint crash) {
        return properties.timings().dispatchDelay() + ambulanceBase(incident)
                .flatMap(base -> travelTimeService.route(base.location(), crash, VehicleType.AMBULANCE))
                .map(Route::minutes).orElse(Double.MAX_VALUE);
    }

    private double driveMinutes(GeoPoint start, GeoPoint crash) {
        return travelTimeService.route(start, crash, VehicleType.VOLUNTEER)
                .map(Route::minutes).orElse(Double.MAX_VALUE);
    }

    /** Never again after a no or after leaving, and not more often than dispatch.max-asks. */
    private boolean mayBeAskedAtAll(List<Assignment> earlierOffers) {
        return earlierOffers.size() < properties.maxAsks() && earlierOffers.stream()
                .allMatch(offer -> offer.getStatus() == AssignmentStatus.EXPIRED || wasWithdrawn(offer));
    }

    /** True if they had an offer in the current round, from either search, and it was not taken back. */
    private static boolean hadTheirTurn(Assignment offer, Instant roundStart) {
        return !wasWithdrawn(offer)
                && (roundStart == null || offer.getClosedAt() == null || !offer.getClosedAt().isBefore(roundStart));
    }

    /** Taken back by the app before the volunteer could answer, so they never said no. */
    private static boolean wasWithdrawn(Assignment offer) {
        return offer.getStatus() == AssignmentStatus.CANCELLED && offer.getAcceptedAt() == null;
    }

    /** If this search never made an offer because the other one had asked everyone, the other one's counts. */
    private static Optional<Instant> lastClosed(SearchType search, List<Assignment> offers) {
        return lastClosed(offers.stream().filter(offer -> offer.isFor(search)).toList())
                .or(() -> lastClosed(offers));
    }

    private static Optional<Instant> lastClosed(List<Assignment> offers) {
        return offers.stream().map(Assignment::getClosedAt).filter(Objects::nonNull).max(Comparator.naturalOrder());
    }
}
