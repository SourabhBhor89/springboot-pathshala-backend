package com.pathshala.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EvaluationResult {
    private Double overallScore;
    private Double technicalScore;
    private Double communicationScore;
    private Double confidenceScore;
    private List<QuestionFeedback> questionFeedbacks;
    private List<String> missingConcepts;
    private List<String> improvementSuggestions;
    private List<String> learningRoadmap;
}
