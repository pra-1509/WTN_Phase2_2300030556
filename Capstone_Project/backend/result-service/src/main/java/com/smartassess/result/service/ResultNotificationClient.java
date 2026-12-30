package com.smartassess.result.service;

import com.smartassess.result.domain.ExamResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class ResultNotificationClient {
    private static final Logger log = LoggerFactory.getLogger(ResultNotificationClient.class);

    private final RestClient restClient;
    private final String internalKey;

    public ResultNotificationClient(@Value("${app.notification-service-url:http://localhost:8086}") String notificationUrl,
                                    @Value("${app.security.internal-service-key:}") String internalKey) {
        this.restClient = RestClient.builder().baseUrl(notificationUrl).build();
        this.internalKey = internalKey == null ? "" : internalKey;
    }

    public void notifyResultPublished(ExamResult result) {
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("resultId", result.getId().toString());
            payload.put("examId", result.getExamId().toString());
            payload.put("examTitle", "Examination " + result.getExamId().toString().substring(0, 8));
            payload.put("studentId", result.getStudentId().toString());
            payload.put("obtainedMarks", result.getObtainedMarks());
            payload.put("totalMarks", result.getTotalMarks());
            payload.put("percentage", result.getPercentage());
            payload.put("status", result.getStatus().name());
            if (result.getRankPosition() != null) {
                payload.put("rankPosition", result.getRankPosition());
            }

            var spec = restClient.post()
                    .uri("/api/v1/notifications/events/result-published")
                    .contentType(MediaType.APPLICATION_JSON);
            if (!internalKey.isBlank()) {
                spec = spec.header("X-Internal-Service-Key", internalKey);
            }
            spec.body(payload).retrieve().toBodilessEntity();
            log.info("Dispatched result-published notification for result {}", result.getId());
        } catch (Exception exception) {
            log.warn("Unable to notify notification-service for result {}: {}", result.getId(), exception.getMessage());
        }
    }
}
