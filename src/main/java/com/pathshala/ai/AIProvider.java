package com.pathshala.ai;

import com.pathshala.dto.response.EvaluationResult;
import com.pathshala.dto.response.GeneratedQuestionsResponse;
import com.pathshala.enums.ExperienceLevel;

import java.util.List;

/**
 * Abstraction layer for AI providers.
 * Swap implementations (Gemini, OpenAI, etc.) without changing business logic.
 */
public interface AIProvider {

    /**
     * Generates a complete set of dynamic questions for the interview using a single API call.
     * Returns 2 scenario, 2 project, and 1 coding question.
     *
     * @param resumeSkills     Skills extracted from candidate's resume
     * @param jdSkills         Skills extracted from the JD
     * @param jdDescription    Full JD text for context
     * @param experienceLevel  Candidate's experience level
     * @return GeneratedQuestionsResponse containing categorized questions
     */
    GeneratedQuestionsResponse generateDynamicQuestions(
            List<String> resumeSkills,
            List<String> jdSkills,
            String jdDescription,
            ExperienceLevel experienceLevel);

    /**
     * Evaluates the entire interview in a single API call.
     *
     * @param questions        List of all question texts in order
     * @param answers          List of all answer transcripts in order (null/empty if not answered)
     * @param jdSkills         Skills required by the JD
     * @param experienceLevel  Candidate's experience level
     * @param candidateExperience Summary of candidate's experience from resume
     * @return EvaluationResult with scores, feedback, roadmap
     */
    EvaluationResult evaluateInterview(
            List<String> questions,
            List<String> answers,
            List<String> jdSkills,
            ExperienceLevel experienceLevel,
            String candidateExperience);
}
