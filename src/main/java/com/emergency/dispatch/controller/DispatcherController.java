package com.emergency.dispatch.controller;

import com.emergency.dispatch.dto.incident.CancelRequest;
import com.emergency.dispatch.dto.incident.IncidentDetail;
import com.emergency.dispatch.dto.incident.IncidentSummary;
import com.emergency.dispatch.dto.incident.InstructionRequest;
import com.emergency.dispatch.dto.incident.LocationRequest;
import com.emergency.dispatch.dto.incident.OptionsView;
import com.emergency.dispatch.dto.incident.RaiseIncidentRequest;
import com.emergency.dispatch.dto.incident.SeenRequest;
import com.emergency.dispatch.dto.incident.SmsView;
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

import java.util.List;

/** MOCK dispatcher console. Needs the PIN. STUB from step S1: P1 implements it. See docs/INTERFACES.md. */
@RestController
@RequestMapping("/dispatcher")
public class DispatcherController {

    @GetMapping("/session")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void checkPin() {
        throw notImplemented();
    }

    @GetMapping("/incidents")
    public List<IncidentSummary> list() {
        throw notImplemented();
    }

    @PostMapping("/incidents")
    @ResponseStatus(HttpStatus.CREATED)
    public IncidentDetail create(@Valid @RequestBody RaiseIncidentRequest request) {
        throw notImplemented();
    }

    @GetMapping("/incidents/{id}")
    public IncidentDetail detail(@PathVariable Long id) {
        throw notImplemented();
    }

    @PutMapping("/incidents/{id}/location")
    public IncidentDetail updateLocation(@PathVariable Long id, @Valid @RequestBody LocationRequest request) {
        throw notImplemented();
    }

    @PostMapping("/incidents/{id}/seen")
    public IncidentDetail markSeen(@PathVariable Long id, @Valid @RequestBody SeenRequest request) {
        throw notImplemented();
    }

    @GetMapping("/incidents/{id}/options")
    public OptionsView options(@PathVariable Long id) {
        throw notImplemented();
    }

    @PostMapping("/incidents/{id}/instructions")
    public IncidentDetail instruct(@PathVariable Long id, @Valid @RequestBody InstructionRequest request) {
        throw notImplemented();
    }

    @PostMapping("/incidents/{id}/cancel")
    public IncidentDetail cancel(@PathVariable Long id, @Valid @RequestBody CancelRequest request) {
        throw notImplemented();
    }

    @PostMapping("/incidents/{id}/complete")
    public IncidentDetail complete(@PathVariable Long id) {
        throw notImplemented();
    }

    @GetMapping("/sms")
    public List<SmsView> smsOutbox() {
        throw notImplemented();
    }

    private static BusinessException notImplemented() {
        return new BusinessException("Not built yet", HttpStatus.NOT_IMPLEMENTED, "NOT_IMPLEMENTED");
    }
}
