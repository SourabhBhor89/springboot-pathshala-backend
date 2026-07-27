package com.pathshala.service.impl;

import com.pathshala.dto.response.ResumeResponse;
import com.pathshala.entity.Resume;
import com.pathshala.exception.ResourceNotFoundException;
import com.pathshala.repository.ResumeRepository;
import com.pathshala.service.ResumeService;
import com.pathshala.util.SkillDictionaryEngine;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class ResumeServiceImpl implements ResumeService {

    private final ResumeRepository resumeRepository;
    private final SkillDictionaryEngine skillDictionaryEngine;

    public ResumeServiceImpl(ResumeRepository resumeRepository, SkillDictionaryEngine skillDictionaryEngine) {
        this.resumeRepository = resumeRepository;
        this.skillDictionaryEngine = skillDictionaryEngine;
    }

    @Override
    @Transactional
    public ResumeResponse uploadResume(Long userId, MultipartFile file) throws IOException {
        File uploadDir = new File("uploads");
        if (!uploadDir.exists()) {
            uploadDir.mkdirs();
        }

        // Clean up previous resume for this user to maintain 1-to-1 mapping
        Optional<Resume> existingResumeOpt = resumeRepository.findByUserId(userId);
        if (existingResumeOpt.isPresent()) {
            Resume oldResume = existingResumeOpt.get();
            try {
                Files.deleteIfExists(Paths.get(oldResume.getFilePath()));
            } catch (IOException ignored) {}
            resumeRepository.delete(oldResume);
            resumeRepository.flush();
        }

        String originalFilename = file.getOriginalFilename();
        String uniqueFilename = UUID.randomUUID() + "_" + (originalFilename != null ? originalFilename : "resume.pdf");
        File destFile = new File(uploadDir, uniqueFilename);
        file.transferTo(destFile);

        String filePath = destFile.getAbsolutePath();

        String extractedText = "";
        try (PDDocument document = Loader.loadPDF(destFile)) {
            PDFTextStripper stripper = new PDFTextStripper();
            extractedText = stripper.getText(document);
        }

        Resume resume = Resume.builder()
                .userId(userId)
                .fileName(originalFilename != null ? originalFilename : "resume.pdf")
                .filePath(filePath)
                .uploadedAt(LocalDateTime.now())
                .build();

        parseResumeText(extractedText, resume);

        Resume savedResume = resumeRepository.save(resume);

        return mapToResponse(savedResume);
    }

    @Override
    @Transactional(readOnly = true)
    public ResumeResponse getResumeDetails(Long id) {
        Resume resume = resumeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found with id: " + id));
        return mapToResponse(resume);
    }

    @Override
    @Transactional(readOnly = true)
    public ResumeResponse getResumeDetailsByUserId(Long userId) {
        Resume resume = resumeRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found for user: " + userId));
        return mapToResponse(resume);
    }

    private void parseResumeText(String text, Resume resume) {
        if (text == null || text.trim().isEmpty()) {
            resume.setSkills("");
            resume.setExperience("");
            resume.setProjects("");
            resume.setEducation("");
            return;
        }

        String[] lines = text.split("\\r?\\n");
        StringBuilder experienceBuilder = new StringBuilder();
        StringBuilder projectsBuilder = new StringBuilder();
        StringBuilder educationBuilder = new StringBuilder();

        String currentSection = "";

        for (String line : lines) {
            String trimmedLine = line.trim();
            if (trimmedLine.isEmpty()) continue;

            String lowerLine = trimmedLine.toLowerCase();

            if (isHeader(lowerLine, "experience", "work history", "employment", "professional background", "work experience", "professional history")) {
                currentSection = "EXPERIENCE";
                continue;
            } else if (isHeader(lowerLine, "projects", "key projects", "personal projects", "academic projects", "coursework projects")) {
                currentSection = "PROJECTS";
                continue;
            } else if (isHeader(lowerLine, "education", "academic", "credentials", "qualifications", "education background", "schooling")) {
                currentSection = "EDUCATION";
                continue;
            }

            if ("EXPERIENCE".equals(currentSection)) {
                experienceBuilder.append(trimmedLine).append("\n");
            } else if ("PROJECTS".equals(currentSection)) {
                projectsBuilder.append(trimmedLine).append("\n");
            } else if ("EDUCATION".equals(currentSection)) {
                educationBuilder.append(trimmedLine).append("\n");
            }
        }

        resume.setExperience(experienceBuilder.toString().trim());
        resume.setProjects(projectsBuilder.toString().trim());
        resume.setEducation(educationBuilder.toString().trim());

        Set<String> skillsSet = skillDictionaryEngine.extractSkills(text);
        resume.setSkills(String.join(",", skillsSet));
    }

    private boolean isHeader(String lowerLine, String... headers) {
        if (lowerLine.length() > 35) {
            return false;
        }
        for (String header : headers) {
            if (lowerLine.equals(header) || lowerLine.contains(header)) {
                return true;
            }
        }
        return false;
    }

    private ResumeResponse mapToResponse(Resume resume) {
        List<String> skillsList = Collections.emptyList();
        if (resume.getSkills() != null && !resume.getSkills().trim().isEmpty()) {
            skillsList = Arrays.asList(resume.getSkills().split(","));
        }
        return ResumeResponse.builder()
                .id(resume.getId())
                .userId(resume.getUserId())
                .fileName(resume.getFileName())
                .filePath(resume.getFilePath())
                .uploadedAt(resume.getUploadedAt())
                .skills(skillsList)
                .experience(resume.getExperience())
                .projects(resume.getProjects())
                .education(resume.getEducation())
                .build();
    }
}
