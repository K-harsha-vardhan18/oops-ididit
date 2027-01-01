package com.emergency.dispatch.controller;

import com.emergency.dispatch.dto.incident.AckRequest;
import com.emergency.dispatch.dto.incident.AnswerRequest;
import com.emergency.dispatch.dto.incident.CancelRequest;
import com.emergency.dispatch.dto.incident.VolunteerView;
import com.emergency.dispatch.service.DispatchService;
import com.emergency.dispatch.service.IncidentService;
import com.emergency.dispatch.service.IncidentViewService;
import com.emergency.dispatch.service.LinkService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Volunteer page. The token opens one offer only. See section 6 of docs/INTERFACES.md. */
@RestController
@RequestMapping("/volunteer/{token}")
@RequiredArgsConstructor
public class VolunteerLinkController {

    private final LinkService links;
    private final IncidentService incidents;
    private final DispatchService dispatch;
    private final IncidentViewService views;

    @GetMapping
    public VolunteerView view(@PathVariable String token) {
        return views.volunteer(links.offerIdForVolunteer(token));
    }

    @PostMapping("/accept")
    public VolunteerView accept(@PathVariable String token) {
        Long id = links.offerIdForVolunteer(token);
        dispatch.accept(id);
        return views.volunteer(id);
    }

    @PostMapping("/reject")
    public VolunteerView reject(@PathVariable String token) {
        Long id = links.offerIdForVolunteer(token);
        dispatch.reject(id);
        return views.volunteer(id);
    }

    @PostMapping("/arrived")
    public VolunteerView arrived(@PathVariable String token) {
        Long id = links.offerIdForVolunteer(token);
        dispatch.markArrived(id);
        return views.volunteer(id);
    }

    @PostMapping("/answers")
    public VolunteerView answer(@PathVariable String token, @Valid @RequestBody AnswerRequest request) {
        Long id = links.offerIdForVolunteer(token);
        incidents.answerByVolunteer(id, request);
        return views.volunteer(id);
    }

    @PostMapping("/worse")
    public VolunteerView victimWorse(@PathVariable String token) {
        Long id = links.offerIdForVolunteer(token);
        incidents.reportWorse(id);
        return views.volunteer(id);
    }

    @PostMapping("/acks")
    public VolunteerView acknowledge(@PathVariable String token, @Valid @RequestBody AckRequest request) {
        Long id = links.offerIdForVolunteer(token);
        incidents.acknowledgeByVolunteer(id, request.noticeId());
        return views.volunteer(id);
    }

    @PostMapping("/cancel")
    public VolunteerView cancel(@PathVariable String token, @Valid @RequestBody CancelRequest request) {
        // The reason is not stored: the data model has a cancel reason for incidents only.
        Long id = links.offerIdForVolunteer(token);
        dispatch.cancelByVolunteer(id);
        return views.volunteer(id);
    }

    @PostMapping("/complete")
    public VolunteerView complete(@PathVariable String token) {
        Long id = links.offerIdForVolunteer(token);
        dispatch.completeByVolunteer(id);
        return views.volunteer(id);
    }
}
