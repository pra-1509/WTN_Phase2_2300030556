package com.smartassess.exam.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ExamNotificationClient {
    private static final Logger log = LoggerFactory.getLogger(ExamNotificationClient.class);

    private final RestClient restClient;
    private final String internalKey;

    public ExamNotificationClient(@Value("${app.notification-service-url:http://localhost:8086}") String notificationServiceUrl,
                                  @Value("${app.security.internal-service-key:}") String internalKey) {
        this.restClient = RestClient.builder().baseUrl(notificationServiceUrl).build();
        this.internalKey = internalKey == null ? "" : internalKey;
    }

    public void notifyExamScheduled(UUID examId, String title, Instant startsAt, Instant endsAt,
                                    int durationMinutes, List<UUID> studentIds) {
        if (studentIds == null || studentIds.isEmpty()) {
            return;
        }
        try {
            var recipients = studentIds.stream()
                    .map(id -> Map.of("userId", id.toString()))
                    .toList();
            var payload = Map.of(
                    "examId", examId.toString(),
                    "examTitle", title,
                    "startsAt", startsAt.toString(),
                    "endsAt", endsAt.toString(),
                    "durationMinutes", durationMinutes,
                    "recipients", recipients,
                    "reminderMinutesBefore", List.of(30));

            var spec = restClient.post()
                    .uri("/api/v1/notifications/events/exam-scheduled")
                    .contentType(MediaType.APPLICATION_JSON);
            if (!internalKey.isBlank()) {
                spec = spec.header("X-Internal-Service-Key", internalKey);
            }
            spec.body(payload).retrieve().toBodilessEntity();
            log.info("Notified {} students about scheduled exam {}", studentIds.size(), examId);
        } catch (Exception exception) {
            log.warn("Unable to notify notification-service for exam {}: {}", examId, exception.getMessage());
        }
    }
}
