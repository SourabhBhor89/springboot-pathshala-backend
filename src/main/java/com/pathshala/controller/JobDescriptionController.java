package com.pathshala.controller;

import com.pathshala.dto.request.JobDescriptionRequest;
import com.pathshala.entity.JobDescription;
import com.pathshala.service.JobDescriptionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/jds")
public class JobDescriptionController {

    private final JobDescriptionService jobDescriptionService;

    public JobDescriptionController(JobDescriptionService jobDescriptionService) {
        this.jobDescriptionService = jobDescriptionService;
    }

    @PostMapping
    public ResponseEntity<JobDescription> createJobDescription(@Valid @RequestBody JobDescriptionRequest request) {
        return new ResponseEntity<>(jobDescriptionService.createJobDescription(request), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<JobDescription> updateJobDescription(
            @PathVariable("id") Long id,
            @Valid @RequestBody JobDescriptionRequest request) {
        return ResponseEntity.ok(jobDescriptionService.updateJobDescription(id, request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<JobDescription> getJobDescription(@PathVariable("id") Long id) {
        return ResponseEntity.ok(jobDescriptionService.getJobDescription(id));
    }
}
