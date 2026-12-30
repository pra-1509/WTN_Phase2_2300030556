package com.smartassess.notification.controller;

import com.smartassess.notification.dto.NotificationDtos;
import com.smartassess.notification.service.NotificationService;
import com.smartassess.notification.service.ReminderSchedulerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {
    private final NotificationService notificationService;
    private final ReminderSchedulerService reminderSchedulerService;

    public NotificationController(NotificationService notificationService,
                                  ReminderSchedulerService reminderSchedulerService) {
        this.notificationService = notificationService;
        this.reminderSchedulerService = reminderSchedulerService;
    }

    @GetMapping
    public List<NotificationDtos.NotificationResponse> listMyNotifications(
            Authentication authentication,
            @RequestParam(defaultValue = "false") boolean unreadOnly) {
        UUID userId = UUID.fromString(authentication.getName());
        return notificationService.listMyNotifications(userId, unreadOnly);
    }

    @GetMapping("/unread-count")
    public NotificationDtos.UnreadCountResponse unreadCount(Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        return notificationService.unreadCount(userId);
    }

    @PatchMapping("/{notificationId}/read")
    public NotificationDtos.NotificationResponse markRead(Authentication authentication,
                                                          @PathVariable UUID notificationId) {
        UUID userId = UUID.fromString(authentication.getName());
        return notificationService.markRead(notificationId, userId);
    }

    @PatchMapping("/read-all")
    public Map<String, Integer> markAllRead(Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        int updated = notificationService.markAllRead(userId);
        return Map.of("updated", updated);
    }

    @DeleteMapping("/{notificationId}")
    public ResponseEntity<Void> deleteNotification(Authentication authentication,
                                                   @PathVariable UUID notificationId) {
        UUID userId = UUID.fromString(authentication.getName());
        notificationService.deleteNotification(notificationId, userId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/preferences")
    public NotificationDtos.PreferenceResponse getPreferences(Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        return notificationService.getPreferences(userId);
    }

    @PutMapping("/preferences")
    public NotificationDtos.PreferenceResponse updatePreferences(
            Authentication authentication,
            @Valid @RequestBody NotificationDtos.PreferenceRequest request) {
        UUID userId = UUID.fromString(authentication.getName());
        return notificationService.updatePreferences(userId, request);
    }

    @PostMapping("/send")
    public ResponseEntity<NotificationDtos.NotificationResponse> send(
            @Valid @RequestBody NotificationDtos.SendNotificationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(notificationService.send(request));
    }

    @PostMapping("/announcements")
    public ResponseEntity<List<NotificationDtos.NotificationResponse>> announce(
            @Valid @RequestBody NotificationDtos.AnnouncementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(notificationService.sendAnnouncement(request));
    }

    @PostMapping("/events/exam-scheduled")
    public ResponseEntity<List<NotificationDtos.NotificationResponse>> examScheduled(
            @Valid @RequestBody NotificationDtos.ExamScheduledEventRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(notificationService.handleExamScheduled(request));
    }

    @PostMapping("/events/result-published")
    public ResponseEntity<NotificationDtos.NotificationResponse> resultPublished(
            @Valid @RequestBody NotificationDtos.ResultPublishedEventRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(notificationService.handleResultPublished(request));
    }

    @PostMapping("/reminders")
    public ResponseEntity<NotificationDtos.ReminderResponse> scheduleReminder(
            @Valid @RequestBody NotificationDtos.ScheduleReminderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(notificationService.scheduleReminder(request));
    }

    @GetMapping("/reminders/exam/{examId}")
    public List<NotificationDtos.ReminderResponse> listRemindersForExam(@PathVariable UUID examId) {
        return notificationService.listRemindersForExam(examId);
    }

    @DeleteMapping("/reminders/exam/{examId}")
    public Map<String, Integer> cancelRemindersForExam(@PathVariable UUID examId) {
        return Map.of("cancelled", notificationService.cancelRemindersForExam(examId));
    }

    @PostMapping("/reminders/dispatch")
    public NotificationDtos.DispatchSummaryResponse dispatchDueReminders() {
        return reminderSchedulerService.dispatchDueReminders();
    }

    @GetMapping("/emails/logs")
    public List<NotificationDtos.EmailDeliveryLogResponse> emailLogs() {
        return notificationService.listRecentEmailLogs();
    }
}
