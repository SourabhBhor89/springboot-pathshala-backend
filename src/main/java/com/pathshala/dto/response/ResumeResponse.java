package com.pathshala.dto.response;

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
public class ResumeResponse {
    private Long id;
    private Long userId;
    private String fileName;
    private String filePath;
    private LocalDateTime uploadedAt;
    private List<String> skills;
    private String experience;
    private String projects;
    private String education;
}
