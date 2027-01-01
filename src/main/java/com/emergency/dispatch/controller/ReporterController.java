package com.emergency.dispatch.controller;

import com.emergency.dispatch.dto.incident.AckRequest;
import com.emergency.dispatch.dto.incident.AnswerRequest;
import com.emergency.dispatch.dto.incident.HelpOfferRequest;
import com.emergency.dispatch.dto.incident.LanguageRequest;
import com.emergency.dispatch.dto.incident.LocationRequest;
import com.emergency.dispatch.dto.incident.ReporterView;
import com.emergency.dispatch.entity.enums.PartyRole;
import com.emergency.dispatch.routing.GeoPoint;
import com.emergency.dispatch.service.DispatchService;
import com.emergency.dispatch.service.IncidentService;
import com.emergency.dispatch.service.IncidentViewService;
import com.emergency.dispatch.service.LinkService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Reporter page. The token opens one incident only. See section 6 of docs/INTERFACES.md. */
@RestController
@RequestMapping("/reporter/{token}")
@RequiredArgsConstructor
public class ReporterController {

    private final LinkService links;
    private final IncidentService incidents;
    private final DispatchService dispatch;
    private final IncidentViewService views;

    @GetMapping
    public ReporterView view(@PathVariable String token) {
        return views.reporter(links.incidentIdForReporter(token));
    }

    @PutMapping("/location")
    public ReporterView updateLocation(@PathVariable String token, @Valid @RequestBody LocationRequest request) {
        Long id = links.incidentIdForReporter(token);
        dispatch.changeLocation(id, new GeoPoint(request.latitude(), request.longitude()));
        return views.reporter(id);
    }

    @PutMapping("/language")
    public ReporterView updateLanguage(@PathVariable String token, @Valid @RequestBody LanguageRequest request) {
        Long id = links.incidentIdForReporter(token);
        incidents.changeLanguage(id, request.language());
        return views.reporter(id);
    }

    @PostMapping("/answers")
    public ReporterView answer(@PathVariable String token, @Valid @RequestBody AnswerRequest request) {
        Long id = links.incidentIdForReporter(token);
        incidents.answerByReporter(id, request);
        return views.reporter(id);
    }

    @PostMapping("/acks")
    public ReporterView acknowledge(@PathVariable String token, @Valid @RequestBody AckRequest request) {
        Long id = links.incidentIdForReporter(token);
        incidents.acknowledge(id, PartyRole.REPORTER, request.noticeId());
        return views.reporter(id);
    }

    @PostMapping("/help")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void offerToHelp(@PathVariable String token, @Valid @RequestBody HelpOfferRequest request) {
        dispatch.offerToPhoneOwner(links.incidentIdForReporter(token), request.phoneNumber());
    }
}
