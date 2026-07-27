package com.pathshala.service;

import com.pathshala.dto.response.ResumeResponse;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface ResumeService {
    ResumeResponse uploadResume(Long userId, MultipartFile file) throws IOException;
    ResumeResponse getResumeDetails(Long id);
    ResumeResponse getResumeDetailsByUserId(Long userId);
}
