package com.emergency.dispatch.controller;

import com.emergency.dispatch.dto.incident.AckRequest;
import com.emergency.dispatch.dto.incident.AmbulanceView;
import com.emergency.dispatch.entity.enums.PartyRole;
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

/** Ambulance page. The token opens one incident only. See section 6 of docs/INTERFACES.md. */
@RestController
@RequestMapping("/ambulance/{token}")
@RequiredArgsConstructor
public class AmbulanceController {

    private final LinkService links;
    private final IncidentService incidents;
    private final IncidentViewService views;

    @GetMapping
    public AmbulanceView view(@PathVariable String token) {
        return views.ambulance(links.incidentIdForAmbulance(token));
    }

    @PostMapping("/acks")
    public AmbulanceView acknowledge(@PathVariable String token, @Valid @RequestBody AckRequest request) {
        Long id = links.incidentIdForAmbulance(token);
        incidents.acknowledge(id, PartyRole.AMBULANCE, request.noticeId());
        return views.ambulance(id);
    }
}
