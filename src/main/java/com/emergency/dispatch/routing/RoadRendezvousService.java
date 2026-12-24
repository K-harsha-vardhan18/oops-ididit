package com.emergency.dispatch.routing;

import com.emergency.dispatch.entity.enums.Tier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Compares Wait, Meet and Direct as described in section 8 of docs/INTERFACES.md.
 * Every time is in minutes after the crash was reported.
 */
public class RoadRendezvousService implements RendezvousService {

    /** Absorbs rounding, so a gain of exactly the minimum still counts. Far below one second. */
    private static final double ROUNDING = 1e-9;

    private record HospitalDrive(Hospital hospital, SnappedPoint place, double minutes) {
    }

    private final RoadNetwork network;
    private final MeetingPointLabels labels;

    public RoadRendezvousService(RoadNetwork network, MeetingPointLabels labels) {
        this.network = network;
        this.labels = labels;
    }

    @Override
    public RendezvousResult compare(RendezvousInput input) {
        CareTimings timings = input.timings();
        Optional<SnappedPoint> crashPlace = network.snap(input.crash());
        if (crashPlace.isEmpty()) {
            return new RendezvousResult(null, null, null, false, reasons(input, null, null, null, null));
        }
        SnappedPoint crash = crashPlace.get();
        DriveTree fromCrash = network.drivesFrom(crash);

        Optional<SnappedPoint> ambulance = network.snap(input.ambulance());
        DriveTree fromAmbulance = ambulance.map(network::drivesFrom).orElse(null);
        Double ambulanceArrival = arrival(timings.dispatchDelay(), fromAmbulance, crash, VehicleType.AMBULANCE);

        DriveTree fromVolunteer = network.snap(input.volunteer()).map(network::drivesFrom).orElse(null);
        Double volunteerArrival =
                arrival(timings.volunteerResponseDelay(), fromVolunteer, crash, VehicleType.VOLUNTEER);

        CareOption wait = null;
        CareOption meet = null;
        CareOption direct = null;
        if (ambulanceArrival != null) {
            double firstHelper = volunteerArrival == null
                    ? ambulanceArrival : Math.min(ambulanceArrival, volunteerArrival);
            wait = waitOption(input, firstHelper, ambulanceArrival, fromAmbulance, fromCrash, crash);
            if (volunteerArrival != null) {
                double ready = readyToLeave(volunteerArrival, timings);
                meet = meetOption(input, firstHelper, ready, fromCrash, fromAmbulance, ambulance.get());
            }
        }
        if (volunteerArrival != null) {
            direct = directOption(input, volunteerArrival, fromCrash);
        }
        List<NotSuggestedReason> reasons = reasons(input, volunteerArrival, ambulanceArrival, wait, meet);
        return new RendezvousResult(wait, meet, direct, reasons.isEmpty(), reasons);
    }

    /** When a vehicle reaches the crash, or null if it cannot. */
    private static Double arrival(double delay, DriveTree drives, SnappedPoint crash, VehicleType vehicle) {
        if (drives == null) {
            return null;
        }
        double minutes = drives.minutesTo(crash, vehicle);
        return Double.isFinite(minutes) ? delay + minutes : null;
    }

    /** When the volunteer can drive off with the victim. */
    private static double readyToLeave(double volunteerArrival, CareTimings timings) {
        return volunteerArrival + timings.decisionDelay() + timings.loading();
    }

    private CareOption waitOption(RendezvousInput input, double firstHelper, double ambulanceArrival,
                                  DriveTree fromAmbulance, DriveTree fromCrash, SnappedPoint crash) {
        return nearestHospital(fromCrash, input.hospitals(), VehicleType.AMBULANCE)
                .map(drive -> new CareOption(firstHelper, ambulanceArrival,
                        ambulanceArrival + input.timings().loading() + drive.minutes(), drive.hospital(), null,
                        List.of(), fromAmbulance.routeTo(crash, VehicleType.AMBULANCE).orElseThrow().points()))
                .orElse(null);
    }

    /**
     * Tries every junction on the volunteer's fastest drive from the crash to where the ambulance starts,
     * and keeps the one where the later of the two arrives soonest.
     */
    private CareOption meetOption(RendezvousInput input, double firstHelper, double ready,
                                  DriveTree fromCrash, DriveTree fromAmbulance, SnappedPoint ambulance) {
        int bestNode = -1;
        double bestContact = Double.POSITIVE_INFINITY;
        for (int node : fromCrash.nodesOnTheWayTo(ambulance)) {
            if (!network.isJunction(node) || fromCrash.startsAt(node)) {
                continue; // the crash itself is not a meeting point
            }
            double volunteerThere = ready + fromCrash.minutesToNode(node, VehicleType.VOLUNTEER);
            double ambulanceThere = input.timings().dispatchDelay()
                    + fromAmbulance.minutesToNode(node, VehicleType.AMBULANCE);
            double contact = Math.max(volunteerThere, ambulanceThere);
            if (contact < bestContact) {
                bestContact = contact;
                bestNode = node;
            }
        }
        if (bestNode < 0) {
            return null;
        }
        RoadNode node = network.nodes().get(bestNode);
        DriveTree fromMeetingPoint = network.drivesFrom(network.placeAt(bestNode));
        Optional<HospitalDrive> hospital =
                nearestHospital(fromMeetingPoint, input.hospitals(), VehicleType.AMBULANCE);
        if (hospital.isEmpty()) {
            return null;
        }
        return new CareOption(firstHelper, bestContact,
                bestContact + input.timings().transfer() + hospital.get().minutes(), hospital.get().hospital(),
                new MeetingPoint(node.id(), node.location(), labels.labelFor(bestNode)),
                fromCrash.routeToNode(bestNode, VehicleType.VOLUNTEER).points(),
                fromAmbulance.routeToNode(bestNode, VehicleType.AMBULANCE).points());
    }

    private CareOption directOption(RendezvousInput input, double volunteerArrival, DriveTree fromCrash) {
        double ready = readyToLeave(volunteerArrival, input.timings());
        return nearestHospital(fromCrash, input.hospitals(), VehicleType.VOLUNTEER)
                .map(drive -> new CareOption(volunteerArrival, ready + drive.minutes(), ready + drive.minutes(),
                        drive.hospital(), null,
                        fromCrash.routeTo(drive.place(), VehicleType.VOLUNTEER).orElseThrow().points(), List.of()))
                .orElse(null);
    }

    /** The hospital that can be reached soonest, or empty if none can be reached. */
    private Optional<HospitalDrive> nearestHospital(DriveTree drives, List<Hospital> hospitals, VehicleType vehicle) {
        List<HospitalDrive> reachable = new ArrayList<>();
        for (Hospital hospital : hospitals) {
            network.snap(hospital.location()).ifPresent(place -> {
                double minutes = drives.minutesTo(place, vehicle);
                if (Double.isFinite(minutes)) {
                    reachable.add(new HospitalDrive(hospital, place, minutes));
                }
            });
        }
        return reachable.stream().min(Comparator.comparingDouble(HospitalDrive::minutes));
    }

    /**
     * Every suggestion rule that fails. A rule that cannot be checked, because a time is missing,
     * is not listed; the missing time itself is reported as NO_VOLUNTEER or NO_ROUTE.
     */
    private static List<NotSuggestedReason> reasons(RendezvousInput input, Double volunteerArrival,
                                                    Double ambulanceArrival, CareOption wait, CareOption meet) {
        if (input.volunteer() == null || input.volunteerTier() == null) {
            return List.of(NotSuggestedReason.NO_VOLUNTEER);
        }
        List<NotSuggestedReason> reasons = new ArrayList<>();
        if (input.volunteerTier() != Tier.TRANSPORTER) {
            reasons.add(NotSuggestedReason.NOT_TRANSPORTER);
        }
        if (volunteerArrival != null && ambulanceArrival != null && volunteerArrival >= ambulanceArrival) {
            reasons.add(NotSuggestedReason.VOLUNTEER_NOT_BEFORE_AMBULANCE);
        }
        if (wait == null || meet == null) {
            reasons.add(NotSuggestedReason.NO_ROUTE);
            return List.copyOf(reasons);
        }
        double gain = wait.paramedicContactMinutes() - meet.paramedicContactMinutes();
        if (gain < input.timings().minContactGain() - ROUNDING) {
            reasons.add(NotSuggestedReason.GAIN_TOO_SMALL);
        }
        if (meet.hospitalMinutes() > wait.hospitalMinutes() + ROUNDING) {
            reasons.add(NotSuggestedReason.HOSPITAL_LATER);
        }
        return List.copyOf(reasons);
    }
}
