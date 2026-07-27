package com.pathshala.controller;

import com.pathshala.dto.request.AnswerSubmitRequest;
import com.pathshala.dto.request.InterviewStartRequest;
import com.pathshala.dto.response.DashboardResponse;
import com.pathshala.entity.InterviewSession;
import com.pathshala.service.InterviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/interviews")
public class InterviewController {

    private final InterviewService interviewService;

    public InterviewController(InterviewService interviewService) {
        this.interviewService = interviewService;
    }

    /**
     * POST /api/v1/interviews/start
     * Starts a new interview session and returns the session with 15 generated questions.
     */
    @PostMapping("/start")
    public ResponseEntity<InterviewSession> startInterview(
            @Valid @RequestBody InterviewStartRequest request) {
        return new ResponseEntity<>(interviewService.startInterview(request), HttpStatus.CREATED);
    }

    /**
     * POST /api/v1/interviews/answer/text
     * Submits a text transcript answer for a specific question.
     */
    @PostMapping("/answer/text")
    public ResponseEntity<Void> submitTextAnswer(
            @Valid @RequestBody AnswerSubmitRequest request) {
        interviewService.submitAnswer(request);
        return ResponseEntity.ok().build();
    }

    /**
     * POST /api/v1/interviews/answer/voice
     * Submits a voice recording — server transcribes via Whisper then stores.
     */
    @PostMapping("/answer/voice")
    public ResponseEntity<Void> submitVoiceAnswer(
            @RequestParam("sessionId") Long sessionId,
            @RequestParam("questionId") Long questionId,
            @RequestParam("audio") MultipartFile audioFile) {
        interviewService.submitVoiceAnswer(sessionId, questionId, audioFile);
        return ResponseEntity.ok().build();
    }

    /**
     * POST /api/v1/interviews/{sessionId}/complete
     * Completes the interview and triggers Gemini evaluation. Returns full dashboard.
     */
    @PostMapping("/{sessionId}/complete")
    public ResponseEntity<DashboardResponse> completeAndEvaluate(
            @PathVariable("sessionId") Long sessionId) {
        return ResponseEntity.ok(interviewService.completeAndEvaluate(sessionId));
    }

    /**
     * GET /api/v1/interviews/{sessionId}/dashboard
     * Returns the full interview dashboard for an evaluated session.
     */
    @GetMapping("/{sessionId}/dashboard")
    public ResponseEntity<DashboardResponse> getDashboard(
            @PathVariable("sessionId") Long sessionId) {
        return ResponseEntity.ok(interviewService.getDashboard(sessionId));
    }

    /**
     * GET /api/v1/interviews/user/{userId}
     * Returns all interview sessions for a user.
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<InterviewSession>> getSessionsByUser(
            @PathVariable("userId") Long userId) {
        return ResponseEntity.ok(interviewService.getSessionsByUser(userId));
    }
}
