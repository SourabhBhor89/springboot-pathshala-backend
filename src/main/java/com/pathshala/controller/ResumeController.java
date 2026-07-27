package com.pathshala.controller;

import com.pathshala.dto.response.ResumeResponse;
import com.pathshala.service.ResumeService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/resumes")
public class ResumeController {

    private final ResumeService resumeService;

    public ResumeController(ResumeService resumeService) {
        this.resumeService = resumeService;
    }

    @PostMapping("/upload")
    public ResponseEntity<ResumeResponse> uploadResume(
            @RequestParam("userId") Long userId,
            @RequestParam("file") MultipartFile file) throws IOException {
        ResumeResponse response = resumeService.uploadResume(userId, file);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResumeResponse> getResumeDetails(@PathVariable("id") Long id) {
        return ResponseEntity.ok(resumeService.getResumeDetails(id));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<ResumeResponse> getResumeDetailsByUserId(@PathVariable("userId") Long userId) {
        return ResponseEntity.ok(resumeService.getResumeDetailsByUserId(userId));
    }
}
