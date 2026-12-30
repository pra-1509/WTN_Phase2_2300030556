package com.smartassess.result.service;

import com.smartassess.result.domain.ExamResult;
import com.smartassess.result.domain.ResultStatus;
import com.smartassess.result.domain.SubjectPerformance;
import com.smartassess.result.repository.ExamResultRepository;
import com.smartassess.result.repository.SubjectPerformanceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AnalyticsService {
    private static final Logger log = LoggerFactory.getLogger(AnalyticsService.class);

    private final ExamResultRepository results;
    private final SubjectPerformanceRepository performances;
    private final String openAiApiKey;
    private final String openAiModel;

    public AnalyticsService(ExamResultRepository results,
                            SubjectPerformanceRepository performances,
                            @Value("${app.openai.api-key:}") String openAiApiKey,
                            @Value("${app.openai.model:gpt-4o-mini}") String openAiModel) {
        this.results = results;
        this.performances = performances;
        this.openAiApiKey = openAiApiKey == null ? "" : openAiApiKey;
        this.openAiModel = openAiModel;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> platformAnalytics() {
        List<ExamResult> all = results.findAll();
        long publishedCount = all.stream().filter(ExamResult::isPublished).count();
        long passedCount = all.stream().filter(r -> r.getStatus() == ResultStatus.PASS).count();
        BigDecimal avgPct = all.isEmpty() ? BigDecimal.ZERO :
                all.stream().map(ExamResult::getPercentage).reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(all.size()), 2, RoundingMode.HALF_UP);
        BigDecimal passRate = all.isEmpty() ? BigDecimal.ZERO :
                BigDecimal.valueOf(passedCount * 100.0 / all.size()).setScale(2, RoundingMode.HALF_UP);

        Map<String, Long> distribution = buildDistribution(all);

        return Map.of(
                "totalResults", all.size(),
                "publishedResults", publishedCount,
                "averagePercentage", avgPct,
                "passRate", passRate,
                "passedCount", passedCount,
                "failedCount", all.size() - passedCount,
                "scoreDistribution", distribution);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> examAnalytics(UUID examId) {
        List<ExamResult> examResults = results.findByExamIdOrderByObtainedMarksDesc(examId);
        long passedCount = examResults.stream().filter(r -> r.getStatus() == ResultStatus.PASS).count();
        BigDecimal avgPct = examResults.isEmpty() ? BigDecimal.ZERO :
                examResults.stream().map(ExamResult::getPercentage).reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(examResults.size()), 2, RoundingMode.HALF_UP);
        BigDecimal highest = examResults.stream().map(ExamResult::getPercentage).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        BigDecimal lowest = examResults.stream().map(ExamResult::getPercentage).min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);

        List<Map<String, Object>> needsImprovement = examResults.stream()
                .filter(r -> r.getPercentage().compareTo(new BigDecimal("50.00")) < 0)
                .map(r -> Map.<String, Object>of(
                        "studentId", r.getStudentId(),
                        "percentage", r.getPercentage(),
                        "obtainedMarks", r.getObtainedMarks(),
                        "totalMarks", r.getTotalMarks(),
                        "status", r.getStatus().name()))
                .toList();

        return Map.of(
                "examId", examId,
                "totalSubmissions", examResults.size(),
                "passedCount", passedCount,
                "failedCount", examResults.size() - passedCount,
                "averagePercentage", avgPct,
                "highestPercentage", highest,
                "lowestPercentage", lowest,
                "scoreDistribution", buildDistribution(examResults),
                "studentsNeedingImprovement", needsImprovement);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> leaderboard(UUID subjectId) {
        List<ExamResult> published = results.findByPublishedTrue().stream()
                .filter(r -> subjectId == null || subjectId.equals(r.getSubjectId()))
                .toList();

        Map<UUID, List<ExamResult>> byStudent = published.stream()
                .collect(Collectors.groupingBy(ExamResult::getStudentId));

        List<Map<String, Object>> entries = new ArrayList<>();
        for (var entry : byStudent.entrySet()) {
            UUID studentId = entry.getKey();
            List<ExamResult> studentResults = entry.getValue().stream()
                    .sorted(Comparator.comparing(ExamResult::getGeneratedAt)).toList();

            BigDecimal avg = studentResults.stream().map(ExamResult::getPercentage)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(studentResults.size()), 2, RoundingMode.HALF_UP);
            BigDecimal best = studentResults.stream().map(ExamResult::getPercentage)
                    .max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);

            int streak = 0;
            for (int i = studentResults.size() - 1; i >= 0; i--) {
                if (studentResults.get(i).getStatus() == ResultStatus.PASS) streak++;
                else break;
            }

            BigDecimal improvement = BigDecimal.ZERO;
            if (studentResults.size() >= 2) {
                improvement = studentResults.get(studentResults.size() - 1).getPercentage()
                        .subtract(studentResults.get(0).getPercentage());
            }

            List<String> badges = computeBadges(studentResults.size(), avg, best, streak, improvement);

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("studentId", studentId);
            row.put("examsCompleted", studentResults.size());
            row.put("averagePercentage", avg);
            row.put("highestPercentage", best);
            row.put("passStreak", streak);
            row.put("improvementDelta", improvement);
            row.put("badges", badges);
            entries.add(row);
        }

        entries.sort(Comparator.comparing((Map<String, Object> m) -> (BigDecimal) m.get("averagePercentage")).reversed()
                .thenComparing((Map<String, Object> m) -> (BigDecimal) m.get("improvementDelta"), Comparator.reverseOrder()));

        for (int i = 0; i < entries.size(); i++) {
            entries.get(i).put("rank", i + 1);
        }
        return entries;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> studentAiSummary(UUID studentId) {
        List<ExamResult> studentResults = results.findByStudentIdAndPublishedTrue(studentId).stream()
                .sorted(Comparator.comparing(ExamResult::getGeneratedAt)).toList();
        List<SubjectPerformance> subjectStats = performances.findByStudentId(studentId);

        BigDecimal avgPct = studentResults.isEmpty() ? BigDecimal.ZERO :
                studentResults.stream().map(ExamResult::getPercentage).reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(studentResults.size()), 2, RoundingMode.HALF_UP);

        List<UUID> strongSubjects = subjectStats.stream()
                .filter(s -> s.getAveragePercentage().compareTo(new BigDecimal("75.00")) >= 0)
                .map(SubjectPerformance::getSubjectId).toList();
        List<UUID> weakSubjects = subjectStats.stream()
                .filter(s -> s.getAveragePercentage().compareTo(new BigDecimal("60.00")) < 0)
                .map(SubjectPerformance::getSubjectId).toList();

        List<String> recommendations = buildRuleBasedRecommendations(studentResults, subjectStats, avgPct);
        String source = "RULE_BASED_FALLBACK";
        String summary;

        if (!openAiApiKey.isBlank() && !studentResults.isEmpty()) {
            String aiSummary = tryGenerateOpenAiSummary(avgPct, studentResults.size(), strongSubjects.size(), weakSubjects.size());
            if (aiSummary != null) {
                summary = aiSummary;
                source = "AI_OPENAI";
            } else {
                summary = buildFallbackSummary(avgPct, studentResults.size(), strongSubjects.size(), weakSubjects.size());
            }
        } else {
            summary = buildFallbackSummary(avgPct, studentResults.size(), strongSubjects.size(), weakSubjects.size());
        }

        int streak = 0;
        for (int i = studentResults.size() - 1; i >= 0; i--) {
            if (studentResults.get(i).getStatus() == ResultStatus.PASS) streak++;
            else break;
        }
        BigDecimal best = studentResults.stream().map(ExamResult::getPercentage).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        BigDecimal improvement = studentResults.size() >= 2
                ? studentResults.get(studentResults.size() - 1).getPercentage().subtract(studentResults.get(0).getPercentage())
                : BigDecimal.ZERO;

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("studentId", studentId);
        response.put("source", source);
        response.put("summary", summary);
        response.put("averagePercentage", avgPct);
        response.put("examsCompleted", studentResults.size());
        response.put("passStreak", streak);
        response.put("improvementDelta", improvement);
        response.put("strongSubjects", strongSubjects);
        response.put("weakSubjects", weakSubjects);
        response.put("recommendations", recommendations);
        response.put("badges", computeBadges(studentResults.size(), avgPct, best, streak, improvement));
        return response;
    }

    @SuppressWarnings("unchecked")
    private String tryGenerateOpenAiSummary(BigDecimal avg, int count, int strongCount, int weakCount) {
        try {
            RestClient client = RestClient.builder().baseUrl("https://api.openai.com/v1").build();
            Map<String, Object> body = Map.of(
                    "model", openAiModel,
                    "temperature", 0.4,
                    "messages", List.of(
                            Map.of("role", "system", "content", "You are an encouraging academic coach. Write a concise 2-sentence performance summary."),
                            Map.of("role", "user", "content", "Student completed " + count + " exams with average " + avg
                                    + "%, " + strongCount + " strong subjects, and " + weakCount + " subjects needing improvement.")));
            Map<String, Object> response = client.post()
                    .uri("/chat/completions")
                    .header("Authorization", "Bearer " + openAiApiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(Map.class);
            if (response == null) return null;
            List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
            if (choices == null || choices.isEmpty()) return null;
            Map<String, Object> msg = (Map<String, Object>) choices.get(0).get("message");
            return msg == null ? null : String.valueOf(msg.get("content")).trim();
        } catch (Exception exception) {
            log.warn("OpenAI summary failed, using rule-based fallback: {}", exception.getMessage());
            return null;
        }
    }

    private String buildFallbackSummary(BigDecimal avg, int count, int strongCount, int weakCount) {
        if (count == 0) {
            return "Complete your first published examination to unlock personalized AI insights, weak-topic detection, and adaptive practice recommendations.";
        }
        String tier = avg.compareTo(new BigDecimal("85")) >= 0 ? "outstanding"
                : avg.compareTo(new BigDecimal("70")) >= 0 ? "strong and consistent"
                : avg.compareTo(new BigDecimal("50")) >= 0 ? "developing steadily"
                : "ready for focused reinforcement";
        return "Across " + count + " published examination(s), your performance is " + tier
                + " with an average score of " + avg + "%. You currently show mastery in "
                + strongCount + " subject(s) and have " + weakCount + " subject(s) prioritized for targeted revision.";
    }

    private List<String> buildRuleBasedRecommendations(List<ExamResult> studentResults,
                                                       List<SubjectPerformance> subjectStats,
                                                       BigDecimal avgPct) {
        List<String> recs = new ArrayList<>();
        if (studentResults.isEmpty()) {
            recs.add("Start with an adaptive Easy-level practice quiz to establish your baseline.");
            recs.add("Review upcoming scheduled exams and enable exam reminders in Notification Settings.");
            return recs;
        }
        if (avgPct.compareTo(new BigDecimal("50")) < 0) {
            recs.add("Focus on core fundamentals using Easy difficulty adaptive practice before attempting timed exams.");
        } else if (avgPct.compareTo(new BigDecimal("75")) < 0) {
            recs.add("Target Medium difficulty practice sets and review explanations for missed MCQs to push above 80%.");
        } else {
            recs.add("Challenge yourself with Hard-level programming and multi-select problems to maintain top-tier accuracy.");
        }
        long weakCount = subjectStats.stream().filter(s -> s.getAveragePercentage().compareTo(new BigDecimal("60")) < 0).count();
        if (weakCount > 0) {
            recs.add("Prioritize your " + weakCount + " lowest-scoring subject(s) with daily 20-minute timed drills.");
        }
        long failedCount = studentResults.stream().filter(r -> r.getStatus() == ResultStatus.FAIL).count();
        if (failedCount > 0) {
            recs.add("Watch out for negative marking on uncertain questions — skip low-confidence guesses during timed tests.");
        }
        recs.add("Review your exam history PDF reports to spot recurring error patterns before the next assessment.");
        return recs;
    }

    private List<String> computeBadges(int count, BigDecimal avg, BigDecimal best, int streak, BigDecimal improvement) {
        List<String> badges = new ArrayList<>();
        if (count >= 1) badges.add("First Assessment");
        if (count >= 5) badges.add("Consistent Learner");
        if (best.compareTo(new BigDecimal("90")) >= 0) badges.add("High Achiever");
        if (avg.compareTo(new BigDecimal("85")) >= 0) badges.add("Honor Roll");
        if (streak >= 3) badges.add("3-Exam Pass Streak");
        if (improvement.compareTo(new BigDecimal("10")) >= 0) badges.add("Rising Star");
        return badges;
    }

    private Map<String, Long> buildDistribution(List<ExamResult> list) {
        Map<String, Long> dist = new LinkedHashMap<>();
        dist.put("0-39%", list.stream().filter(r -> r.getPercentage().doubleValue() < 40).count());
        dist.put("40-59%", list.stream().filter(r -> r.getPercentage().doubleValue() >= 40 && r.getPercentage().doubleValue() < 60).count());
        dist.put("60-79%", list.stream().filter(r -> r.getPercentage().doubleValue() >= 60 && r.getPercentage().doubleValue() < 80).count());
        dist.put("80-100%", list.stream().filter(r -> r.getPercentage().doubleValue() >= 80).count());
        return dist;
    }
}
