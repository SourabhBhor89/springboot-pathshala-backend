package com.pathshala.service.impl;

import com.pathshala.ai.AIProvider;
import com.pathshala.dto.request.AnswerSubmitRequest;
import com.pathshala.dto.request.InterviewStartRequest;
import com.pathshala.dto.response.DashboardResponse;
import com.pathshala.dto.response.EvaluationResult;
import com.pathshala.dto.response.GeneratedQuestionsResponse;
import com.pathshala.dto.response.QuestionFeedback;
import com.pathshala.entity.InterviewAnswer;
import com.pathshala.entity.InterviewQuestion;
import com.pathshala.entity.InterviewSession;
import com.pathshala.entity.JobDescription;
import com.pathshala.entity.Resume;
import com.pathshala.enums.InterviewStatus;
import com.pathshala.enums.QuestionCategory;
import com.pathshala.exception.ResourceNotFoundException;
import com.pathshala.repository.InterviewAnswerRepository;
import com.pathshala.repository.InterviewQuestionRepository;
import com.pathshala.repository.InterviewSessionRepository;
import com.pathshala.repository.JobDescriptionRepository;
import com.pathshala.repository.ResumeRepository;
import com.pathshala.service.InterviewService;
import com.pathshala.stt.SpeechToTextProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class InterviewServiceImpl implements InterviewService {

    private final InterviewSessionRepository sessionRepository;
    private final InterviewQuestionRepository questionRepository;
    private final InterviewAnswerRepository answerRepository;
    private final ResumeRepository resumeRepository;
    private final JobDescriptionRepository jobDescriptionRepository;
    private final AIProvider aiProvider;
    private final SpeechToTextProvider sttProvider;

    public InterviewServiceImpl(
            InterviewSessionRepository sessionRepository,
            InterviewQuestionRepository questionRepository,
            InterviewAnswerRepository answerRepository,
            ResumeRepository resumeRepository,
            JobDescriptionRepository jobDescriptionRepository,
            AIProvider aiProvider,
            SpeechToTextProvider sttProvider) {
        this.sessionRepository = sessionRepository;
        this.questionRepository = questionRepository;
        this.answerRepository = answerRepository;
        this.resumeRepository = resumeRepository;
        this.jobDescriptionRepository = jobDescriptionRepository;
        this.aiProvider = aiProvider;
        this.sttProvider = sttProvider;
    }

    @Override
    @Transactional
    public InterviewSession startInterview(InterviewStartRequest request) {
        Resume resume = resumeRepository.findById(request.getResumeId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found: " + request.getResumeId()));

        JobDescription jd = jobDescriptionRepository.findById(request.getJobDescriptionId())
                .orElseThrow(() -> new ResourceNotFoundException("JD not found: " + request.getJobDescriptionId()));

        InterviewSession session = InterviewSession.builder()
                .userId(request.getUserId())
                .resumeId(request.getResumeId())
                .jobDescriptionId(request.getJobDescriptionId())
                .experienceLevel(request.getExperienceLevel())
                .status(InterviewStatus.IN_PROGRESS)
                .build();
        session = sessionRepository.save(session);

        List<String> resumeSkills = parseCommaSeparated(resume.getSkills());
        List<String> jdSkills = parseCommaSeparated(jd.getSkills());

        // ─── Generate 5 AI-powered dynamic questions (single Gemini call) ───
        GeneratedQuestionsResponse aiQuestions = aiProvider.generateDynamicQuestions(
                resumeSkills, jdSkills, jd.getDescription(), request.getExperienceLevel());

        List<InterviewQuestion> questions = new ArrayList<>();
        int order = 1;

        // 10 technical questions from static JD/Resume skills (2 per skill, up to 5 skills)
        List<String> techSkills = new ArrayList<>(jdSkills);
        if (techSkills.isEmpty()) techSkills.addAll(resumeSkills);
        Collections.shuffle(techSkills);
        int skillCount = Math.min(5, techSkills.size());
        for (int i = 0; i < skillCount; i++) {
            String skill = techSkills.get(i);
            // Generate 2 technical questions per selected skill
            for (int q = 1; q <= 2; q++) {
                questions.add(buildQuestion(session.getId(),
                        "Explain your experience and best practices with " + skill + " (question " + q + ")",
                        QuestionCategory.TECHNICAL, skill, order++));
            }
        }
        // Pad to 10 if fewer skills
        while (questions.size() < 10) {
            questions.add(buildQuestion(session.getId(),
                    "Describe a challenging technical problem you solved and your approach.",
                    QuestionCategory.TECHNICAL, "GENERAL", order++));
        }

        // 2 Scenario questions (AI-generated)
        for (String sq : aiQuestions.getScenarioQuestions()) {
            questions.add(buildQuestion(session.getId(), sq, QuestionCategory.SCENARIO, "SCENARIO", order++));
        }

        // 2 Project questions (AI-generated)
        for (String pq : aiQuestions.getProjectQuestions()) {
            questions.add(buildQuestion(session.getId(), pq, QuestionCategory.PROJECT, "PROJECT", order++));
        }

        // 1 Coding question (AI-generated)
        if (aiQuestions.getCodingQuestion() != null && !aiQuestions.getCodingQuestion().isBlank()) {
            questions.add(buildQuestion(session.getId(), aiQuestions.getCodingQuestion(),
                    QuestionCategory.CODING, "CODING", order));
        }

        // Trim to exactly 15
        List<InterviewQuestion> finalQuestions = questions.subList(0, Math.min(15, questions.size()));
        questionRepository.saveAll(finalQuestions);

        return session;
    }

    @Override
    @Transactional
    public void submitAnswer(AnswerSubmitRequest request) {
        validateSessionAndQuestion(request.getSessionId(), request.getQuestionId());

        InterviewAnswer answer = answerRepository
                .findByInterviewQuestionId(request.getQuestionId())
                .orElse(InterviewAnswer.builder()
                        .interviewQuestionId(request.getQuestionId())
                        .build());

        answer.setTranscript(request.getTranscript());
        answerRepository.save(answer);
    }

    @Override
    @Transactional
    public void submitVoiceAnswer(Long sessionId, Long questionId, MultipartFile audioFile) {
        validateSessionAndQuestion(sessionId, questionId);

        String transcript = sttProvider.transcribe(audioFile);

        InterviewAnswer answer = answerRepository
                .findByInterviewQuestionId(questionId)
                .orElse(InterviewAnswer.builder()
                        .interviewQuestionId(questionId)
                        .build());

        answer.setTranscript(transcript);
        answerRepository.save(answer);
    }

    @Override
    @Transactional
    public DashboardResponse completeAndEvaluate(Long sessionId) {
        InterviewSession session = getSession(sessionId);

        if (session.getStatus() == InterviewStatus.EVALUATED) {
            return buildDashboard(session);
        }

        session.setStatus(InterviewStatus.COMPLETED);
        sessionRepository.save(session);

        // Gather all Q&A pairs
        List<InterviewQuestion> questions = questionRepository
                .findByInterviewSessionIdOrderByQuestionOrderAsc(sessionId);

        List<Long> questionIds = questions.stream()
                .map(InterviewQuestion::getId)
                .collect(Collectors.toList());

        List<InterviewAnswer> answers = answerRepository.findByInterviewQuestionIdIn(questionIds);

        // Build ordered parallel lists
        List<String> questionTexts = questions.stream()
                .map(InterviewQuestion::getQuestionText)
                .collect(Collectors.toList());

        List<String> answerTranscripts = questions.stream()
                .map(q -> answers.stream()
                        .filter(a -> a.getInterviewQuestionId().equals(q.getId()))
                        .map(InterviewAnswer::getTranscript)
                        .findFirst()
                        .orElse("[No answer provided]"))
                .collect(Collectors.toList());

        // Fetch context
        JobDescription jd = jobDescriptionRepository.findById(session.getJobDescriptionId())
                .orElseThrow(() -> new ResourceNotFoundException("JD not found"));
        Resume resume = resumeRepository.findById(session.getResumeId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));

        List<String> jdSkills = parseCommaSeparated(jd.getSkills());

        // ─── Single Gemini evaluation call ───
        EvaluationResult evaluation = aiProvider.evaluateInterview(
                questionTexts,
                answerTranscripts,
                jdSkills,
                session.getExperienceLevel(),
                resume.getExperience());

        // Persist per-question scores into answer entities
        for (int i = 0; i < questions.size() && i < evaluation.getQuestionFeedbacks().size(); i++) {
            InterviewQuestion q = questions.get(i);
            QuestionFeedback fb = evaluation.getQuestionFeedbacks().get(i);
            InterviewAnswer answer = answers.stream()
                    .filter(a -> a.getInterviewQuestionId().equals(q.getId()))
                    .findFirst()
                    .orElse(InterviewAnswer.builder().interviewQuestionId(q.getId()).build());
            answer.setScore(fb.getScore());
            answer.setFeedback(fb.getFeedback());
            answerRepository.save(answer);
        }

        // Persist session-level scores
        session.setOverallScore(evaluation.getOverallScore());
        session.setTechnicalScore(evaluation.getTechnicalScore());
        session.setCommunicationScore(evaluation.getCommunicationScore());
        session.setConfidenceScore(evaluation.getConfidenceScore());
        session.setMissingConcepts(String.join("|", evaluation.getMissingConcepts()));
        session.setImprovementSuggestions(String.join("|", evaluation.getImprovementSuggestions()));
        session.setLearningRoadmap(String.join("|", evaluation.getLearningRoadmap()));
        session.setStatus(InterviewStatus.EVALUATED);
        sessionRepository.save(session);

        return buildDashboard(session, evaluation.getQuestionFeedbacks());
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(Long sessionId) {
        InterviewSession session = getSession(sessionId);
        return buildDashboard(session);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InterviewSession> getSessionsByUser(Long userId) {
        return sessionRepository.findByUserId(userId);
    }

    // ─────────────────────────────── Helpers ───────────────────────────────

    private InterviewQuestion buildQuestion(Long sessionId, String text, QuestionCategory category, String tech, int order) {
        return InterviewQuestion.builder()
                .interviewSessionId(sessionId)
                .questionText(text)
                .category(category)
                .technology(tech)
                .questionOrder(order)
                .build();
    }

    private void validateSessionAndQuestion(Long sessionId, Long questionId) {
        InterviewSession session = getSession(sessionId);
        if (session.getStatus() == InterviewStatus.EVALUATED) {
            throw new IllegalStateException("Cannot submit answers to an already evaluated session.");
        }
        questionRepository.findById(questionId)
                .filter(q -> q.getInterviewSessionId().equals(sessionId))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Question " + questionId + " not found in session " + sessionId));
    }

    private InterviewSession getSession(Long sessionId) {
        return sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Interview session not found: " + sessionId));
    }

    private DashboardResponse buildDashboard(InterviewSession session) {
        List<InterviewQuestion> questions = questionRepository
                .findByInterviewSessionIdOrderByQuestionOrderAsc(session.getId());
        List<Long> qIds = questions.stream().map(InterviewQuestion::getId).collect(Collectors.toList());
        List<InterviewAnswer> answers = answerRepository.findByInterviewQuestionIdIn(qIds);

        List<QuestionFeedback> feedbacks = questions.stream().map(q -> {
            InterviewAnswer ans = answers.stream()
                    .filter(a -> a.getInterviewQuestionId().equals(q.getId()))
                    .findFirst().orElse(null);
            return QuestionFeedback.builder()
                    .questionText(q.getQuestionText())
                    .answerTranscript(ans != null ? ans.getTranscript() : null)
                    .score(ans != null ? ans.getScore() : null)
                    .feedback(ans != null ? ans.getFeedback() : null)
                    .build();
        }).collect(Collectors.toList());

        return buildDashboard(session, feedbacks);
    }

    private DashboardResponse buildDashboard(InterviewSession session, List<QuestionFeedback> feedbacks) {
        return DashboardResponse.builder()
                .sessionId(session.getId())
                .userId(session.getUserId())
                .resumeId(session.getResumeId())
                .jobDescriptionId(session.getJobDescriptionId())
                .status(session.getStatus())
                .experienceLevel(session.getExperienceLevel())
                .createdAt(session.getCreatedAt())
                .overallScore(session.getOverallScore())
                .technicalScore(session.getTechnicalScore())
                .communicationScore(session.getCommunicationScore())
                .confidenceScore(session.getConfidenceScore())
                .questionFeedbacks(feedbacks)
                .missingConcepts(splitPipe(session.getMissingConcepts()))
                .improvementSuggestions(splitPipe(session.getImprovementSuggestions()))
                .learningRoadmap(splitPipe(session.getLearningRoadmap()))
                .build();
    }

    private List<String> parseCommaSeparated(String raw) {
        if (raw == null || raw.isBlank()) return Collections.emptyList();
        return Arrays.asList(raw.split(","));
    }

    private List<String> splitPipe(String raw) {
        if (raw == null || raw.isBlank()) return Collections.emptyList();
        return Arrays.asList(raw.split("\\|"));
    }
}
