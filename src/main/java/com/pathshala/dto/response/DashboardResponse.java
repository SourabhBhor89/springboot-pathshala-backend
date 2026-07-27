package com.pathshala.dto.response;

import com.pathshala.enums.ExperienceLevel;
import com.pathshala.enums.InterviewStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DashboardResponse {
    // Session metadata
    private Long sessionId;
    private Long userId;
    private Long resumeId;
    private Long jobDescriptionId;
    private InterviewStatus status;
    private ExperienceLevel experienceLevel;
    private LocalDateTime createdAt;

    // Questions and answers
    private List<QuestionFeedback> questionFeedbacks;

    // Evaluation scores
    private Double overallScore;
    private Double technicalScore;
    private Double communicationScore;
    private Double confidenceScore;

    // Improvement guidance
    private List<String> missingConcepts;
    private List<String> improvementSuggestions;
    private List<String> learningRoadmap;
}
