package com.pathshala.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuestionFeedback {
    private String questionText;
    private String answerTranscript;
    private Double score;
    private String feedback;
    private String idealAnswer;
}
