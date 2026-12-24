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
import com.emergency.dispatch.entity.enums.IncidentSource;
import com.emergency.dispatch.routing.GeoPoint;
import com.emergency.dispatch.service.DispatchService;
import com.emergency.dispatch.service.IncidentService;
import com.emergency.dispatch.service.IncidentViewService;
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

import java.util.List;

/** MOCK dispatcher console. Needs the PIN. See section 6 of docs/INTERFACES.md. */
@RestController
@RequestMapping("/dispatcher")
@RequiredArgsConstructor
public class DispatcherController {

    private final IncidentService incidents;
    private final DispatchService dispatch;
    private final IncidentViewService views;

    @GetMapping("/session")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void checkPin() {
        // Nothing to do: PinInterceptor has already refused a missing or wrong PIN.
    }

    @GetMapping("/incidents")
    public List<IncidentSummary> list() {
        return views.summaries();
    }

    @PostMapping("/incidents")
    @ResponseStatus(HttpStatus.CREATED)
    public IncidentDetail create(@Valid @RequestBody RaiseIncidentRequest request) {
        return views.detail(incidents.raise(request, IncidentSource.DISPATCHER).getId());
    }

    @GetMapping("/incidents/{id}")
    public IncidentDetail detail(@PathVariable Long id) {
        return views.detail(id);
    }

    @PutMapping("/incidents/{id}/location")
    public IncidentDetail updateLocation(@PathVariable Long id, @Valid @RequestBody LocationRequest request) {
        dispatch.changeLocation(id, new GeoPoint(request.latitude(), request.longitude()));
        return views.detail(id);
    }

    @PostMapping("/incidents/{id}/seen")
    public IncidentDetail markSeen(@PathVariable Long id, @Valid @RequestBody SeenRequest request) {
        incidents.markSeen(id, request);
        return views.detail(id);
    }

    @GetMapping("/incidents/{id}/options")
    public OptionsView options(@PathVariable Long id) {
        return views.options(id);
    }

    @PostMapping("/incidents/{id}/instructions")
    public IncidentDetail instruct(@PathVariable Long id, @Valid @RequestBody InstructionRequest request) {
        incidents.instruct(id, request);
        return views.detail(id);
    }

    @PostMapping("/incidents/{id}/cancel")
    public IncidentDetail cancel(@PathVariable Long id, @Valid @RequestBody CancelRequest request) {
        dispatch.cancelIncident(id, request.reason());
        return views.detail(id);
    }

    @PostMapping("/incidents/{id}/complete")
    public IncidentDetail complete(@PathVariable Long id) {
        dispatch.completeIncident(id);
        return views.detail(id);
    }

    @GetMapping("/sms")
    public List<SmsView> smsOutbox() {
        return views.smsOutbox();
    }
}
