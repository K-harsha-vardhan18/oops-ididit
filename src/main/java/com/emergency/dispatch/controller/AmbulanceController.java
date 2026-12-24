package com.emergency.dispatch.controller;

import com.emergency.dispatch.dto.incident.AckRequest;
import com.emergency.dispatch.dto.incident.AmbulanceView;
import com.emergency.dispatch.exception.BusinessException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Ambulance page. The token opens one incident only. STUB from step S1: P1 implements it. See docs/INTERFACES.md. */
@RestController
@RequestMapping("/ambulance/{token}")
public class AmbulanceController {

    @GetMapping
    public AmbulanceView view(@PathVariable String token) {
        throw notImplemented();
    }

    @PostMapping("/acks")
    public AmbulanceView acknowledge(@PathVariable String token, @Valid @RequestBody AckRequest request) {
        throw notImplemented();
    }

    private static BusinessException notImplemented() {
        return new BusinessException("Not built yet", HttpStatus.NOT_IMPLEMENTED, "NOT_IMPLEMENTED");
    }
}
