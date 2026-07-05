package com.emergency.dispatch.controller;

import com.emergency.dispatch.dto.assignment.AssignmentAcceptResponse;
import com.emergency.dispatch.dto.assignment.AssignmentResponse;
import com.emergency.dispatch.service.AssignmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/assignments")
@RequiredArgsConstructor
public class AssignmentController {

    private final AssignmentService assignmentService;

    @GetMapping
    public List<AssignmentResponse> findAll() {
        return assignmentService.findAll();
    }

    @GetMapping("/{id}")
    public AssignmentResponse findById(@PathVariable Long id) {
        return assignmentService.findById(id);
    }

    @PutMapping("/{id}/accept")
    public AssignmentAcceptResponse accept(@PathVariable Long id) {
        return assignmentService.accept(id);
    }

    @PutMapping("/{id}/reject")
    public AssignmentResponse reject(@PathVariable Long id) {
        return assignmentService.reject(id);
    }

    @PutMapping("/{id}/complete")
    public AssignmentResponse complete(@PathVariable Long id) {
        return assignmentService.complete(id);
    }
}
