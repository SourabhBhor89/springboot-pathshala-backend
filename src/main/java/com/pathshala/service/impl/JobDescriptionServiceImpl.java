package com.pathshala.service.impl;

import com.pathshala.dto.request.JobDescriptionRequest;
import com.pathshala.entity.JobDescription;
import com.pathshala.exception.ResourceNotFoundException;
import com.pathshala.repository.JobDescriptionRepository;
import com.pathshala.service.JobDescriptionService;
import com.pathshala.util.JdParsingEngine;
import com.pathshala.util.SkillDictionaryEngine;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
public class JobDescriptionServiceImpl implements JobDescriptionService {

    private final JobDescriptionRepository jobDescriptionRepository;
    private final JdParsingEngine jdParsingEngine;
    private final SkillDictionaryEngine skillDictionaryEngine;

    public JobDescriptionServiceImpl(
            JobDescriptionRepository jobDescriptionRepository,
            JdParsingEngine jdParsingEngine,
            SkillDictionaryEngine skillDictionaryEngine) {
        this.jobDescriptionRepository = jobDescriptionRepository;
        this.jdParsingEngine = jdParsingEngine;
        this.skillDictionaryEngine = skillDictionaryEngine;
    }

    @Override
    @Transactional
    public JobDescription createJobDescription(JobDescriptionRequest request) {
        JobDescription jd = JobDescription.builder()
                .title(request.getTitle())
                .companyName(request.getCompanyName())
                .description(request.getDescription())
                .build();

        parseAndPopulate(request.getDescription(), jd);

        return jobDescriptionRepository.save(jd);
    }

    @Override
    @Transactional
    public JobDescription updateJobDescription(Long id, JobDescriptionRequest request) {
        JobDescription jd = jobDescriptionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("JobDescription not found with id: " + id));

        jd.setTitle(request.getTitle());
        jd.setCompanyName(request.getCompanyName());
        jd.setDescription(request.getDescription());

        parseAndPopulate(request.getDescription(), jd);

        return jobDescriptionRepository.save(jd);
    }

    @Override
    @Transactional(readOnly = true)
    public JobDescription getJobDescription(Long id) {
        return jobDescriptionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("JobDescription not found with id: " + id));
    }

    private void parseAndPopulate(String description, JobDescription jd) {
        Set<String> skills = skillDictionaryEngine.extractSkills(description);
        int exp = jdParsingEngine.extractRequiredExperience(description);
        Set<String> keywords = jdParsingEngine.extractKeywords(description);

        jd.setSkills(String.join(",", skills));
        jd.setRequiredExperience(exp);
        jd.setKeywords(String.join(",", keywords));
    }
}
