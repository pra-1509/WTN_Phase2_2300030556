package com.smartassess.notification.dto;

import com.smartassess.notification.domain.EmailStatus;
import com.smartassess.notification.domain.NotificationChannel;
import com.smartassess.notification.domain.NotificationType;
import com.smartassess.notification.domain.ReminderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class NotificationDtos {
    private NotificationDtos() {}

    public record Recipient(@NotNull UUID userId, @Email String email) {}

    public record SendNotificationRequest(
            @NotNull UUID recipientId,
            @Email String recipientEmail,
            @NotNull NotificationType type,
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 4000) String message,
            String referenceType,
            UUID referenceId,
            NotificationChannel channel) {}

    public record AnnouncementRequest(
            @NotEmpty @Valid List<Recipient> recipients,
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 4000) String message,
            boolean sendEmail) {}

    public record ExamScheduledEventRequest(
            @NotNull UUID examId,
            @NotBlank @Size(max = 200) String examTitle,
            @NotNull Instant startsAt,
            Instant endsAt,
            Integer durationMinutes,
            @NotEmpty @Valid List<Recipient> recipients,
            List<Integer> reminderMinutesBefore) {}

    public record ScheduleReminderRequest(
            @NotNull UUID examId,
            @NotBlank @Size(max = 200) String examTitle,
            @NotNull UUID recipientId,
            @Email String recipientEmail,
            @NotNull Instant examStartsAt,
            @Min(1) @Max(10080) int minutesBefore) {}

    public record ResultPublishedEventRequest(
            @NotNull UUID resultId,
            @NotNull UUID examId,
            @NotBlank @Size(max = 200) String examTitle,
            @NotNull UUID studentId,
            @Email String studentEmail,
            BigDecimal obtainedMarks,
            BigDecimal totalMarks,
            BigDecimal percentage,
            String status,
            Integer rankPosition) {}

    public record NotificationResponse(
            UUID id,
            UUID recipientId,
            String recipientEmail,
            NotificationType type,
            String title,
            String message,
            String referenceType,
            UUID referenceId,
            NotificationChannel channel,
            boolean read,
            Instant readAt,
            Instant createdAt) {}

    public record UnreadCountResponse(long unreadCount) {}

    public record PreferenceRequest(
            boolean emailEnabled,
            boolean inAppEnabled,
            boolean websocketEnabled,
            boolean examRemindersEnabled,
            boolean resultAlertsEnabled,
            @Min(5) @Max(1440) int reminderMinutesBefore) {}

    public record PreferenceResponse(
            UUID userId,
            boolean emailEnabled,
            boolean inAppEnabled,
            boolean websocketEnabled,
            boolean examRemindersEnabled,
            boolean resultAlertsEnabled,
            int reminderMinutesBefore,
            Instant updatedAt) {}

    public record ReminderResponse(
            UUID id,
            UUID examId,
            String examTitle,
            UUID recipientId,
            String recipientEmail,
            Instant examStartsAt,
            Instant remindAt,
            int minutesBefore,
            ReminderStatus status,
            Instant sentAt,
            int attempts,
            String lastError) {}

    public record EmailDeliveryLogResponse(
            UUID id,
            UUID notificationId,
            String recipientEmail,
            String subject,
            EmailStatus status,
            String errorMessage,
            int attemptCount,
            Instant createdAt,
            Instant sentAt) {}

    public record DispatchSummaryResponse(int processed, int sent, int failed) {}
}
