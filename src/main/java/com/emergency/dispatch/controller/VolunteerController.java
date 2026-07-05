package com.emergency.dispatch.controller;

import com.emergency.dispatch.dto.volunteer.VolunteerRequest;
import com.emergency.dispatch.dto.volunteer.VolunteerResponse;
import com.emergency.dispatch.dto.volunteer.VolunteerUpdateRequest;
import com.emergency.dispatch.service.VolunteerService;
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
@RequestMapping("/volunteers")
@RequiredArgsConstructor
public class VolunteerController {

    private final VolunteerService volunteerService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VolunteerResponse create(@Valid @RequestBody VolunteerRequest request) {
        return volunteerService.create(request);
    }

    @GetMapping
    public List<VolunteerResponse> findAll() {
        return volunteerService.findAll();
    }

    @GetMapping("/{id}")
    public VolunteerResponse findById(@PathVariable Long id) {
        return volunteerService.findById(id);
    }

    @PutMapping("/{id}")
    public VolunteerResponse update(@PathVariable Long id, @Valid @RequestBody VolunteerUpdateRequest request) {
        return volunteerService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        volunteerService.delete(id);
    }
}
