package com.pathshala.service;

import com.pathshala.dto.request.JobDescriptionRequest;
import com.pathshala.entity.JobDescription;

public interface JobDescriptionService {
    JobDescription createJobDescription(JobDescriptionRequest request);
    JobDescription updateJobDescription(Long id, JobDescriptionRequest request);
    JobDescription getJobDescription(Long id);
}
