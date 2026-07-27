package com.pathshala.ai;

import com.pathshala.dto.response.EvaluationResult;
import com.pathshala.dto.response.GeneratedQuestionsResponse;
import com.pathshala.dto.response.QuestionFeedback;
import com.pathshala.enums.ExperienceLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Component
@Slf4j
public class GeminiProvider implements AIProvider {

    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String model;

    public GeminiProvider(
            WebClient.Builder webClientBuilder,
            ObjectMapper objectMapper,
            @Value("${pathshala.ai.gemini.base-url}") String baseUrl,
            @Value("${pathshala.ai.gemini.api-key}") String apiKey,
            @Value("${pathshala.ai.gemini.model}") String model) {
        this.webClient = webClientBuilder.baseUrl(baseUrl).build();
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public GeneratedQuestionsResponse generateDynamicQuestions(
            List<String> resumeSkills,
            List<String> jdSkills,
            String jdDescription,
            ExperienceLevel experienceLevel) {

        String prompt = buildQuestionGenerationPrompt(resumeSkills, jdSkills, jdDescription, experienceLevel);
        String rawJson = callGemini(prompt);

        return parseGeneratedQuestions(rawJson);
    }

    @Override
    public EvaluationResult evaluateInterview(
            List<String> questions,
            List<String> answers,
            List<String> jdSkills,
            ExperienceLevel experienceLevel,
            String candidateExperience) {

        String prompt = buildEvaluationPrompt(questions, answers, jdSkills, experienceLevel, candidateExperience);
        String rawJson = callGemini(prompt);

        return parseEvaluationResult(rawJson, questions, answers);
    }

    // ─────────────────────────────── Prompt Builders ───────────────────────────────

    private String buildQuestionGenerationPrompt(
            List<String> resumeSkills, List<String> jdSkills,
            String jdDescription, ExperienceLevel experienceLevel) {

        return """
                You are an expert technical interviewer. Generate exactly 5 interview questions in valid JSON format.
                
                Context:
                - Candidate Experience Level: %s
                - Candidate Resume Skills: %s
                - Job Description Required Skills: %s
                - Job Description: %s
                
                Generate:
                - 2 Scenario-based questions (real-world problem solving)
                - 2 Project-based questions (past project experience)
                - 1 Coding/technical challenge question
                
                Respond ONLY with valid JSON in this exact structure (no markdown, no explanation):
                {
                  "scenarioQuestions": ["question1", "question2"],
                  "projectQuestions": ["question1", "question2"],
                  "codingQuestion": "question"
                }
                """.formatted(
                experienceLevel.name(),
                String.join(", ", resumeSkills),
                String.join(", ", jdSkills),
                jdDescription.length() > 500 ? jdDescription.substring(0, 500) + "..." : jdDescription
        );
    }

    private String buildEvaluationPrompt(
            List<String> questions, List<String> answers,
            List<String> jdSkills, ExperienceLevel experienceLevel,
            String candidateExperience) {

        StringBuilder qa = new StringBuilder();
        for (int i = 0; i < questions.size(); i++) {
            qa.append(i + 1).append(". Q: ").append(questions.get(i)).append("\n");
            String answer = (i < answers.size() && answers.get(i) != null) ? answers.get(i) : "[No answer provided]";
            qa.append("   A: ").append(answer).append("\n\n");
        }

        return """
                You are an expert technical interview evaluator. Evaluate the following interview and respond ONLY with valid JSON (no markdown, no explanation).
                
                Candidate Profile:
                - Experience Level: %s
                - Candidate Experience Summary: %s
                - Job Required Skills: %s
                
                Interview Questions and Answers:
                %s
                
                Evaluate and respond with this EXACT JSON structure:
                {
                  "overallScore": <0-10>,
                  "technicalScore": <0-10>,
                  "communicationScore": <0-10>,
                  "confidenceScore": <0-10>,
                  "questionFeedbacks": [
                    {
                      "questionText": "...",
                      "answerTranscript": "...",
                      "score": <0-10>,
                      "feedback": "specific feedback",
                      "idealAnswer": "brief ideal answer"
                    }
                  ],
                  "missingConcepts": ["concept1", "concept2"],
                  "improvementSuggestions": ["suggestion1", "suggestion2"],
                  "learningRoadmap": ["step1", "step2", "step3"]
                }
                """.formatted(
                experienceLevel.name(),
                candidateExperience != null ? candidateExperience : "Not provided",
                String.join(", ", jdSkills),
                qa
        );
    }

    // ─────────────────────────────── HTTP Execution ───────────────────────────────

    private String callGemini(String prompt) {
        String requestBody = """
                {
                  "contents": [
                    {
                      "parts": [
                        { "text": %s }
                      ]
                    }
                  ],
                  "generationConfig": {
                    "temperature": 0.7,
                    "maxOutputTokens": 4096,
                    "responseMimeType": "application/json"
                  }
                }
                """.formatted(toJsonString(prompt));

        try {
            String response = webClient.post()
                    .uri("/models/{model}:generateContent?key={key}", model, apiKey)
                    .header("Content-Type", "application/json")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            return extractTextFromGeminiResponse(response);
        } catch (Exception e) {
            log.error("Gemini API call failed: {}", e.getMessage(), e);
            throw new RuntimeException("AI service unavailable: " + e.getMessage(), e);
        }
    }

    private String extractTextFromGeminiResponse(String response) {
        try {
            JsonNode root = objectMapper.readTree(response);
            return root.path("candidates")
                    .path(0)
                    .path("content")
                    .path("parts")
                    .path(0)
                    .path("text")
                    .asText();
        } catch (Exception e) {
            log.error("Failed to parse Gemini response: {}", response);
            throw new RuntimeException("Failed to parse Gemini response", e);
        }
    }

    // ─────────────────────────────── Response Parsers ───────────────────────────────

    private GeneratedQuestionsResponse parseGeneratedQuestions(String json) {
        try {
            String cleanJson = cleanJson(json);
            JsonNode root = objectMapper.readTree(cleanJson);

            List<String> scenario = new ArrayList<>();
            root.path("scenarioQuestions").forEach(n -> scenario.add(n.asText()));

            List<String> project = new ArrayList<>();
            root.path("projectQuestions").forEach(n -> project.add(n.asText()));

            String coding = root.path("codingQuestion").asText();

            return GeneratedQuestionsResponse.builder()
                    .scenarioQuestions(scenario)
                    .projectQuestions(project)
                    .codingQuestion(coding)
                    .build();
        } catch (Exception e) {
            log.error("Failed to parse generated questions: {}", json, e);
            return GeneratedQuestionsResponse.builder()
                    .scenarioQuestions(Collections.emptyList())
                    .projectQuestions(Collections.emptyList())
                    .codingQuestion("Could not generate coding question")
                    .build();
        }
    }

    private EvaluationResult parseEvaluationResult(String json, List<String> questions, List<String> answers) {
        try {
            String cleanJson = cleanJson(json);
            JsonNode root = objectMapper.readTree(cleanJson);

            List<QuestionFeedback> feedbacks = new ArrayList<>();
            JsonNode feedbacksNode = root.path("questionFeedbacks");
            if (feedbacksNode.isArray()) {
                for (JsonNode fb : feedbacksNode) {
                    feedbacks.add(QuestionFeedback.builder()
                            .questionText(fb.path("questionText").asText())
                            .answerTranscript(fb.path("answerTranscript").asText())
                            .score(fb.path("score").asDouble())
                            .feedback(fb.path("feedback").asText())
                            .idealAnswer(fb.path("idealAnswer").asText())
                            .build());
                }
            }

            List<String> missing = new ArrayList<>();
            root.path("missingConcepts").forEach(n -> missing.add(n.asText()));

            List<String> suggestions = new ArrayList<>();
            root.path("improvementSuggestions").forEach(n -> suggestions.add(n.asText()));

            List<String> roadmap = new ArrayList<>();
            root.path("learningRoadmap").forEach(n -> roadmap.add(n.asText()));

            return EvaluationResult.builder()
                    .overallScore(root.path("overallScore").asDouble())
                    .technicalScore(root.path("technicalScore").asDouble())
                    .communicationScore(root.path("communicationScore").asDouble())
                    .confidenceScore(root.path("confidenceScore").asDouble())
                    .questionFeedbacks(feedbacks)
                    .missingConcepts(missing)
                    .improvementSuggestions(suggestions)
                    .learningRoadmap(roadmap)
                    .build();
        } catch (Exception e) {
            log.error("Failed to parse evaluation result: {}", json, e);
            return EvaluationResult.builder()
                    .overallScore(0.0)
                    .technicalScore(0.0)
                    .communicationScore(0.0)
                    .confidenceScore(0.0)
                    .questionFeedbacks(Collections.emptyList())
                    .missingConcepts(Collections.emptyList())
                    .improvementSuggestions(Collections.emptyList())
                    .learningRoadmap(Collections.emptyList())
                    .build();
        }
    }

    // ─────────────────────────────── Utilities ───────────────────────────────

    private String cleanJson(String raw) {
        if (raw == null) return "{}";
        String trimmed = raw.trim();
        // Strip markdown code fences if present
        if (trimmed.startsWith("```")) {
            trimmed = trimmed.replaceAll("^```[a-zA-Z]*\\n?", "").replaceAll("```$", "").trim();
        }
        return trimmed;
    }

    private String toJsonString(String text) {
        try {
            return objectMapper.writeValueAsString(text);
        } catch (Exception e) {
            return "\"" + text.replace("\"", "\\\"") + "\"";
        }
    }
}
