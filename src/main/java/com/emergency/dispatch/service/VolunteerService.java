package com.emergency.dispatch.service;

import com.emergency.dispatch.config.DispatchConstants;
import com.emergency.dispatch.dto.volunteer.VolunteerRequest;
import com.emergency.dispatch.dto.volunteer.VolunteerResponse;
import com.emergency.dispatch.dto.volunteer.VolunteerUpdateRequest;
import com.emergency.dispatch.entity.Hub;
import com.emergency.dispatch.entity.Volunteer;
import com.emergency.dispatch.exception.BusinessException;
import com.emergency.dispatch.exception.ResourceNotFoundException;
import com.emergency.dispatch.mapper.VolunteerMapper;
import com.emergency.dispatch.repository.AssignmentRepository;
import com.emergency.dispatch.repository.VolunteerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class VolunteerService {

    private final VolunteerRepository volunteerRepository;
    private final AssignmentRepository assignmentRepository;
    private final HubService hubService;
    private final VolunteerMapper volunteerMapper;

    @Transactional
    public VolunteerResponse create(VolunteerRequest request) {
        Hub hub = hubService.getHub(request.getHubId());
        Volunteer volunteer = volunteerMapper.toEntity(request, hub);
        return volunteerMapper.toResponse(volunteerRepository.save(volunteer));
    }

    public List<VolunteerResponse> findAll() {
        return volunteerRepository.findAll().stream()
                .map(volunteerMapper::toResponse)
                .toList();
    }

    public VolunteerResponse findById(Long id) {
        return volunteerMapper.toResponse(getVolunteer(id));
    }

    @Transactional
    public VolunteerResponse update(Long id, VolunteerUpdateRequest request) {
        Volunteer volunteer = getVolunteer(id);
        Hub hub = hubService.getHub(request.getHubId());
        volunteerMapper.updateEntity(volunteer, request, hub);
        return volunteerMapper.toResponse(volunteerRepository.save(volunteer));
    }

    @Transactional
    public void delete(Long id) {
        Volunteer volunteer = getVolunteer(id);
        if (assignmentRepository.existsByVolunteerIdAndStatusIn(id, DispatchConstants.ACTIVE_ASSIGNMENT_STATUSES)) {
            throw new BusinessException("Cannot delete volunteer with an active assignment", HttpStatus.CONFLICT);
        }
        volunteerRepository.delete(volunteer);
    }

    Volunteer getVolunteer(Long id) {
        return volunteerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Volunteer", id));
    }
}
