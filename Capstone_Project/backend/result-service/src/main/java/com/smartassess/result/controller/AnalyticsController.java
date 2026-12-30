package com.smartassess.result.controller;

import com.smartassess.result.service.AnalyticsService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {
    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/platform")
    public Map<String, Object> platform() {
        return analyticsService.platformAnalytics();
    }

    @GetMapping("/exams/{examId}")
    public Map<String, Object> exam(@PathVariable UUID examId) {
        return analyticsService.examAnalytics(examId);
    }

    @GetMapping("/leaderboard")
    public List<Map<String, Object>> leaderboard(@RequestParam(required = false) UUID subjectId) {
        return analyticsService.leaderboard(subjectId);
    }

    @GetMapping("/students/{studentId}/ai-summary")
    public Map<String, Object> studentAiSummary(Authentication authentication, @PathVariable UUID studentId) {
        boolean privileged = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_FACULTY") || a.getAuthority().equals("ROLE_ADMIN"));
        if (!privileged && !authentication.getName().equals(studentId.toString())) {
            throw new IllegalArgumentException("You can only view your own performance summary");
        }
        return analyticsService.studentAiSummary(studentId);
    }
}
