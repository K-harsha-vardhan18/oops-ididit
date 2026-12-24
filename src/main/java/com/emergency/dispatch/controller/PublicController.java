package com.emergency.dispatch.controller;

import com.emergency.dispatch.dto.incident.IncidentLink;
import com.emergency.dispatch.dto.incident.RaiseIncidentRequest;
import com.emergency.dispatch.entity.HelpRequest;
import com.emergency.dispatch.entity.enums.IncidentSource;
import com.emergency.dispatch.service.IncidentService;
import com.emergency.dispatch.util.LinkPaths;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Open to anyone: the Accident button. See section 6 of docs/INTERFACES.md. */
@RestController
@RequestMapping("/public")
@RequiredArgsConstructor
public class PublicController {

    private final IncidentService incidents;

    @PostMapping("/incidents")
    @ResponseStatus(HttpStatus.CREATED)
    public IncidentLink raise(@Valid @RequestBody RaiseIncidentRequest request) {
        HelpRequest incident = incidents.raise(request, IncidentSource.WEB);
        return new IncidentLink(incident.getReporterToken(), LinkPaths.reporter(incident));
    }
}
