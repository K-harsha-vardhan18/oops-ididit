package com.emergency.dispatch.service;

import com.emergency.dispatch.exception.BusinessException;
import com.emergency.dispatch.exception.ErrorCodes;
import com.emergency.dispatch.repository.AssignmentRepository;
import com.emergency.dispatch.repository.HelpRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Turns the secret token of a link into the one incident or offer it opens. Never log tokens. */
@Service
@RequiredArgsConstructor
public class LinkService {

    private final HelpRequestRepository helpRequestRepository;
    private final AssignmentRepository assignmentRepository;

    public Long incidentIdForReporter(String token) {
        return helpRequestRepository.findIdByReporterToken(token).orElseThrow(LinkService::notFound);
    }

    public Long incidentIdForAmbulance(String token) {
        return helpRequestRepository.findIdByAmbulanceToken(token).orElseThrow(LinkService::notFound);
    }

    public Long offerIdForVolunteer(String token) {
        return assignmentRepository.findIdByToken(token).orElseThrow(LinkService::notFound);
    }

    private static BusinessException notFound() {
        return new BusinessException("This link does not work", HttpStatus.NOT_FOUND, ErrorCodes.LINK_NOT_FOUND);
    }
}
