package com.emergency.dispatch.service;

import com.emergency.dispatch.config.DispatchConstants;
import com.emergency.dispatch.entity.Assignment;
import com.emergency.dispatch.entity.HelpRequest;
import com.emergency.dispatch.entity.Hub;
import com.emergency.dispatch.entity.Volunteer;
import com.emergency.dispatch.entity.enums.AssignmentStatus;
import com.emergency.dispatch.entity.enums.RequestStatus;
import com.emergency.dispatch.entity.enums.VolunteerStatus;
import com.emergency.dispatch.exception.BusinessException;
import com.emergency.dispatch.exception.ResourceNotFoundException;
import com.emergency.dispatch.repository.AssignmentRepository;
import com.emergency.dispatch.repository.HelpRequestRepository;
import com.emergency.dispatch.repository.HubRepository;
import com.emergency.dispatch.repository.VolunteerRepository;
import com.emergency.dispatch.util.HaversineUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DispatchService {

    private final HubRepository hubRepository;
    private final AssignmentRepository assignmentRepository;
    private final VolunteerRepository volunteerRepository;
    private final HelpRequestRepository helpRequestRepository;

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

    @Transactional
    public void offerToNextVolunteer(Long requestId) {
        HelpRequest request = helpRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Request", requestId));

        if (assignmentRepository.existsByRequestIdAndStatusIn(requestId, DispatchConstants.ACTIVE_ASSIGNMENT_STATUSES)) {
            return;
        }

        if (request.getStatus() == RequestStatus.ASSIGNED || request.getStatus() == RequestStatus.COMPLETED) {
            return;
        }

        Set<Long> alreadyContacted = assignmentRepository.findByRequestId(requestId).stream()
                .map(assignment -> assignment.getVolunteer().getId())
                .collect(Collectors.toSet());

        List<Hub> rankedHubs = rankHubsByDistance(request.getLatitude(), request.getLongitude());

        for (Hub hub : rankedHubs) {
            List<Volunteer> eligibleVolunteers = volunteerRepository.findEligibleForDispatch(
                    hub.getId(), VolunteerStatus.AVAILABLE, request.getRequestType());

            for (Volunteer volunteer : eligibleVolunteers) {
                if (alreadyContacted.contains(volunteer.getId())) {
                    continue;
                }
                if (assignmentRepository.existsByVolunteerIdAndStatusIn(
                        volunteer.getId(), DispatchConstants.ACTIVE_ASSIGNMENT_STATUSES)) {
                    continue;
                }

                Assignment assignment = Assignment.builder()
                        .request(request)
                        .volunteer(volunteer)
                        .status(AssignmentStatus.ASSIGNED)
                        .build();
                assignmentRepository.save(assignment);
                return;
            }
        }

        request.setStatus(RequestStatus.UNASSIGNED);
        helpRequestRepository.save(request);
    }
}
