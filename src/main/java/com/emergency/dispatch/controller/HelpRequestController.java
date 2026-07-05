package com.emergency.dispatch.controller;

import com.emergency.dispatch.dto.request.HelpRequestCreateRequest;
import com.emergency.dispatch.dto.request.HelpRequestResponse;
import com.emergency.dispatch.service.HelpRequestService;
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

@RestController
@RequestMapping("/requests")
@RequiredArgsConstructor
public class HelpRequestController {

    private final HelpRequestService helpRequestService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HelpRequestResponse create(@Valid @RequestBody HelpRequestCreateRequest request) {
        return helpRequestService.create(request);
    }

    @GetMapping
    public List<HelpRequestResponse> findAll() {
        return helpRequestService.findAll();
    }

    @GetMapping("/{id}")
    public HelpRequestResponse findById(@PathVariable Long id) {
        return helpRequestService.findById(id);
    }

    @PutMapping("/{id}/complete")
    public HelpRequestResponse markCompleted(@PathVariable Long id) {
        return helpRequestService.markCompleted(id);
    }
}
