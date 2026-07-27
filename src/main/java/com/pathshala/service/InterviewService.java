package com.pathshala.service;

import com.pathshala.dto.request.AnswerSubmitRequest;
import com.pathshala.dto.request.InterviewStartRequest;
import com.pathshala.dto.response.DashboardResponse;
import com.pathshala.entity.InterviewSession;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface InterviewService {

    /**
     * Starts a new interview session: generates 15 questions (10 from bank + 5 from AI).
     */
    InterviewSession startInterview(InterviewStartRequest request);

    /**
     * Stores a text answer for a specific question.
     */
    void submitAnswer(AnswerSubmitRequest request);

    /**
     * Transcribes an audio file via STT provider and stores the transcript.
     */
    void submitVoiceAnswer(Long sessionId, Long questionId, MultipartFile audioFile);

    /**
     * Triggers evaluation via a single Gemini call and persists scores.
     */
    DashboardResponse completeAndEvaluate(Long sessionId);

    /**
     * Fetches the full dashboard for a completed session.
     */
    DashboardResponse getDashboard(Long sessionId);

    /**
     * Returns all sessions for a user.
     */
    List<InterviewSession> getSessionsByUser(Long userId);
}
