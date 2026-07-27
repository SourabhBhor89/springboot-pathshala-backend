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
public class GeneratedQuestionsResponse {
    private List<String> scenarioQuestions;
    private List<String> projectQuestions;
    private String codingQuestion;
}
