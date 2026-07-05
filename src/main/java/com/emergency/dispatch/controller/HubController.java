package com.emergency.dispatch.controller;

import com.emergency.dispatch.dto.hub.HubRequest;
import com.emergency.dispatch.dto.hub.HubResponse;
import com.emergency.dispatch.service.HubService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/hubs")
@RequiredArgsConstructor
public class HubController {

    private final HubService hubService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HubResponse create(@Valid @RequestBody HubRequest request) {
        return hubService.create(request);
    }

    @GetMapping
    public List<HubResponse> findAll() {
        return hubService.findAll();
    }

    @GetMapping("/{id}")
    public HubResponse findById(@PathVariable Long id) {
        return hubService.findById(id);
    }

    @PutMapping("/{id}")
    public HubResponse update(@PathVariable Long id, @Valid @RequestBody HubRequest request) {
        return hubService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        hubService.delete(id);
    }
}
