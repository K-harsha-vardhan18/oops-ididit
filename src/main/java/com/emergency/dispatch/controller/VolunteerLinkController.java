package com.emergency.dispatch.controller;

import com.emergency.dispatch.dto.incident.AckRequest;
import com.emergency.dispatch.dto.incident.AnswerRequest;
import com.emergency.dispatch.dto.incident.CancelRequest;
import com.emergency.dispatch.dto.incident.VolunteerView;
import com.emergency.dispatch.exception.BusinessException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Volunteer page. The token opens one offer only. STUB from step S1: P1 implements it. See docs/INTERFACES.md. */
@RestController
@RequestMapping("/volunteer/{token}")
public class VolunteerLinkController {

    @GetMapping
    public VolunteerView view(@PathVariable String token) {
        throw notImplemented();
    }

    @PostMapping("/accept")
    public VolunteerView accept(@PathVariable String token) {
        throw notImplemented();
    }

    @PostMapping("/reject")
    public VolunteerView reject(@PathVariable String token) {
        throw notImplemented();
    }

    @PostMapping("/arrived")
    public VolunteerView arrived(@PathVariable String token) {
        throw notImplemented();
    }

    @PostMapping("/answers")
    public VolunteerView answer(@PathVariable String token, @Valid @RequestBody AnswerRequest request) {
        throw notImplemented();
    }

    @PostMapping("/worse")
    public VolunteerView victimWorse(@PathVariable String token) {
        throw notImplemented();
    }

    @PostMapping("/acks")
    public VolunteerView acknowledge(@PathVariable String token, @Valid @RequestBody AckRequest request) {
        throw notImplemented();
    }

    @PostMapping("/cancel")
    public VolunteerView cancel(@PathVariable String token, @Valid @RequestBody CancelRequest request) {
        throw notImplemented();
    }

    @PostMapping("/complete")
    public VolunteerView complete(@PathVariable String token) {
        throw notImplemented();
    }

    private static BusinessException notImplemented() {
        return new BusinessException("Not built yet", HttpStatus.NOT_IMPLEMENTED, "NOT_IMPLEMENTED");
    }
}
