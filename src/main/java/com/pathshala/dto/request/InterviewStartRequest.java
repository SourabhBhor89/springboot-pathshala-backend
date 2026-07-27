package com.pathshala.dto.request;

import com.pathshala.enums.ExperienceLevel;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InterviewStartRequest {

    @NotNull(message = "userId is required")
    private Long userId;

    @NotNull(message = "resumeId is required")
    private Long resumeId;

    @NotNull(message = "jobDescriptionId is required")
    private Long jobDescriptionId;

    @NotNull(message = "experienceLevel is required")
    private ExperienceLevel experienceLevel;
}
