package com.emergency.dispatch.controller;

import com.emergency.dispatch.dto.incident.IncidentLink;
import com.emergency.dispatch.dto.incident.RaiseIncidentRequest;
import com.emergency.dispatch.exception.BusinessException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Open to anyone: the Accident button. STUB from step S1: P1 implements it. See docs/INTERFACES.md. */
@RestController
@RequestMapping("/public")
public class PublicController {

    @PostMapping("/incidents")
    @ResponseStatus(HttpStatus.CREATED)
    public IncidentLink raise(@Valid @RequestBody RaiseIncidentRequest request) {
        throw notImplemented();
    }

    private static BusinessException notImplemented() {
        return new BusinessException("Not built yet", HttpStatus.NOT_IMPLEMENTED, "NOT_IMPLEMENTED");
    }
}
