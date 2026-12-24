package com.emergency.dispatch.controller;

import com.emergency.dispatch.dto.incident.AckRequest;
import com.emergency.dispatch.dto.incident.AnswerRequest;
import com.emergency.dispatch.dto.incident.HelpOfferRequest;
import com.emergency.dispatch.dto.incident.LanguageRequest;
import com.emergency.dispatch.dto.incident.LocationRequest;
import com.emergency.dispatch.dto.incident.ReporterView;
import com.emergency.dispatch.exception.BusinessException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Reporter page. The token opens one incident only. STUB from step S1: P1 implements it. See docs/INTERFACES.md. */
@RestController
@RequestMapping("/reporter/{token}")
public class ReporterController {

    @GetMapping
    public ReporterView view(@PathVariable String token) {
        throw notImplemented();
    }

    @PutMapping("/location")
    public ReporterView updateLocation(@PathVariable String token, @Valid @RequestBody LocationRequest request) {
        throw notImplemented();
    }

    @PutMapping("/language")
    public ReporterView updateLanguage(@PathVariable String token, @Valid @RequestBody LanguageRequest request) {
        throw notImplemented();
    }

    @PostMapping("/answers")
    public ReporterView answer(@PathVariable String token, @Valid @RequestBody AnswerRequest request) {
        throw notImplemented();
    }

    @PostMapping("/acks")
    public ReporterView acknowledge(@PathVariable String token, @Valid @RequestBody AckRequest request) {
        throw notImplemented();
    }

    @PostMapping("/help")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void offerToHelp(@PathVariable String token, @Valid @RequestBody HelpOfferRequest request) {
        throw notImplemented();
    }

    private static BusinessException notImplemented() {
        return new BusinessException("Not built yet", HttpStatus.NOT_IMPLEMENTED, "NOT_IMPLEMENTED");
    }
}
