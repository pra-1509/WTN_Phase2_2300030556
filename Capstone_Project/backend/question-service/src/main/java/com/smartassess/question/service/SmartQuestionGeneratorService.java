package com.smartassess.question.service;

import com.smartassess.question.domain.Difficulty;
import com.smartassess.question.domain.QuestionType;
import com.smartassess.question.dto.QuestionDtos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class SmartQuestionGeneratorService {
    private static final Logger log = LoggerFactory.getLogger(SmartQuestionGeneratorService.class);

    private final String openAiApiKey;
    private final String openAiModel;

    public SmartQuestionGeneratorService(@Value("${app.openai.api-key:}") String openAiApiKey,
                                         @Value("${app.openai.model:gpt-4o-mini}") String openAiModel) {
        this.openAiApiKey = openAiApiKey == null ? "" : openAiApiKey;
        this.openAiModel = openAiModel;
    }

    public List<DraftQuestion> generateDrafts(UUID subjectId, String topic, Difficulty difficulty, int count) {
        int safeCount = Math.max(1, Math.min(count, 10));
        if (!openAiApiKey.isBlank()) {
            try {
                List<DraftQuestion> aiDrafts = generateViaOpenAi(subjectId, topic, difficulty, safeCount);
                if (!aiDrafts.isEmpty()) {
                    return aiDrafts;
                }
            } catch (Exception exception) {
                log.warn("OpenAI question generation failed, falling back to structured template drafts: {}", exception.getMessage());
            }
        }
        return generateFallbackDrafts(subjectId, topic, difficulty, safeCount);
    }

    @SuppressWarnings("unchecked")
    private List<DraftQuestion> generateViaOpenAi(UUID subjectId, String topic, Difficulty difficulty, int count) throws Exception {
        RestClient client = RestClient.builder().baseUrl("https://api.openai.com/v1").build();
        String prompt = "Generate " + count + " draft multiple-choice questions on \"" + topic
                + "\" at " + difficulty + " difficulty. Return strict JSON array with keys: "
                + "prompt, explanation, options (array of 4 objects with label A-D, text, correct boolean). "
                + "Exactly one option must be correct. Do not wrap in markdown.";

        Map<String, Object> body = Map.of(
                "model", openAiModel,
                "temperature", 0.4,
                "messages", List.of(
                        Map.of("role", "system", "content", "You are an academic exam author. Always reply with a valid JSON array only."),
                        Map.of("role", "user", "content", prompt)));

        Map<String, Object> response = client.post()
                .uri("/chat/completions")
                .header("Authorization", "Bearer " + openAiApiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);

        if (response == null) return List.of();
        List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
        if (choices == null || choices.isEmpty()) return List.of();
        Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
        if (message == null || message.get("content") == null) return List.of();

        String content = message.get("content").toString().trim();
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        List<Map<String, Object>> parsed = mapper.readValue(content, List.class);

        List<DraftQuestion> drafts = new ArrayList<>();
        for (Map<String, Object> item : parsed) {
            List<Map<String, Object>> rawOptions = (List<Map<String, Object>>) item.get("options");
            List<QuestionDtos.OptionRequest> options = rawOptions.stream()
                    .map(opt -> new QuestionDtos.OptionRequest(
                            String.valueOf(opt.get("label")),
                            String.valueOf(opt.get("text")),
                            Boolean.TRUE.equals(opt.get("correct"))))
                    .toList();
            drafts.add(new DraftQuestion(
                    subjectId,
                    QuestionType.SINGLE_CHOICE,
                    difficulty,
                    String.valueOf(item.get("prompt")),
                    String.valueOf(item.getOrDefault("explanation", "")),
                    BigDecimal.valueOf(difficulty == Difficulty.HARD ? 3 : difficulty == Difficulty.MEDIUM ? 2 : 1),
                    BigDecimal.ZERO,
                    false,
                    Set.of(topic.toLowerCase().replaceAll("\\s+", "-"), "ai-draft"),
                    options,
                    "AI_OPENAI"));
        }
        return drafts;
    }

    private List<DraftQuestion> generateFallbackDrafts(UUID subjectId, String topic, Difficulty difficulty, int count) {
        String cleanTopic = topic == null || topic.isBlank() ? "Core Concepts" : topic.trim();
        List<String> stems = List.of(
                "Which statement best describes the primary goal of %s in a %s-level scenario?",
                "When applying %s to solve a real-world engineering problem, which practice is most effective?",
                "What is the most common pitfall developers face when implementing %s?",
                "Which complexity or performance characteristic is directly associated with %s?",
                "In a production system, how should %s be validated before deployment?",
                "Which design principle pairs most naturally with %s?",
                "When debugging issues related to %s, which diagnostic step should come first?",
                "Which metric best measures the effectiveness of a %s solution?",
                "What distinguishes an advanced %s approach from a naive implementation?",
                "Which trade-off must be evaluated when optimizing %s?"
        );

        BigDecimal marks = BigDecimal.valueOf(difficulty == Difficulty.HARD ? 3 : difficulty == Difficulty.MEDIUM ? 2 : 1);
        List<DraftQuestion> drafts = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String prompt = stems.get(i % stems.size()).formatted(cleanTopic, difficulty.name().toLowerCase());
            List<QuestionDtos.OptionRequest> options = List.of(
                    new QuestionDtos.OptionRequest("A", "Applying " + cleanTopic + " systematically with clear boundaries, invariants, and measurable validation", true),
                    new QuestionDtos.OptionRequest("B", "Ignoring edge cases and relying solely on manual ad-hoc checks for " + cleanTopic, false),
                    new QuestionDtos.OptionRequest("C", "Hardcoding assumptions about " + cleanTopic + " without testing failure paths", false),
                    new QuestionDtos.OptionRequest("D", "Bypassing standard architecture constraints to accelerate initial " + cleanTopic + " setup", false)
            );
            drafts.add(new DraftQuestion(
                    subjectId,
                    QuestionType.SINGLE_CHOICE,
                    difficulty,
                    prompt,
                    "Draft generated via rule-based fallback because OpenAI API key is not configured. Please review and refine all options before publishing.",
                    marks,
                    BigDecimal.ZERO,
                    false,
                    Set.of(cleanTopic.toLowerCase().replaceAll("\\s+", "-"), "draft", "review-required"),
                    options,
                    "RULE_BASED_FALLBACK"));
        }
        return drafts;
    }

    public record DraftQuestion(
            UUID subjectId,
            QuestionType type,
            Difficulty difficulty,
            String prompt,
            String explanation,
            BigDecimal marks,
            BigDecimal negativeMarks,
            boolean published,
            Set<String> tags,
            List<QuestionDtos.OptionRequest> options,
            String source) {}
}
