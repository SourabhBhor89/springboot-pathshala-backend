package com.pathshala.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AnswerSubmitRequest {

    @NotNull(message = "sessionId is required")
    private Long sessionId;

    @NotNull(message = "questionId is required")
    private Long questionId;

    // Text transcript — provided either directly or via STT processing
    private String transcript;
}
