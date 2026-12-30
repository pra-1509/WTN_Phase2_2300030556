package com.smartassess.notification.service;

import com.smartassess.notification.domain.Notification;
import com.smartassess.notification.domain.NotificationChannel;
import com.smartassess.notification.domain.NotificationPreference;
import com.smartassess.notification.domain.NotificationType;
import com.smartassess.notification.domain.ReminderStatus;
import com.smartassess.notification.domain.ScheduledReminder;
import com.smartassess.notification.dto.NotificationDtos;
import com.smartassess.notification.repository.EmailDeliveryLogRepository;
import com.smartassess.notification.repository.NotificationPreferenceRepository;
import com.smartassess.notification.repository.NotificationRepository;
import com.smartassess.notification.repository.ScheduledReminderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final DateTimeFormatter UTC_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'").withZone(ZoneOffset.UTC);

    private final NotificationRepository notifications;
    private final NotificationPreferenceRepository preferences;
    private final ScheduledReminderRepository reminders;
    private final EmailDeliveryLogRepository emailLogs;
    private final EmailDeliveryService emailDeliveryService;
    private final SimpMessagingTemplate messagingTemplate;
    private final int defaultReminderMinutes;

    public NotificationService(NotificationRepository notifications,
                               NotificationPreferenceRepository preferences,
                               ScheduledReminderRepository reminders,
                               EmailDeliveryLogRepository emailLogs,
                               EmailDeliveryService emailDeliveryService,
                               SimpMessagingTemplate messagingTemplate,
                               @Value("${app.reminders.default-minutes-before:30}") int defaultReminderMinutes) {
        this.notifications = notifications;
        this.preferences = preferences;
        this.reminders = reminders;
        this.emailLogs = emailLogs;
        this.emailDeliveryService = emailDeliveryService;
        this.messagingTemplate = messagingTemplate;
        this.defaultReminderMinutes = defaultReminderMinutes;
    }

    @Transactional
    public NotificationDtos.NotificationResponse send(NotificationDtos.SendNotificationRequest request) {
        NotificationPreference pref = getOrCreateDefaultPreference(request.recipientId());
        NotificationChannel channel = request.channel() == null ? NotificationChannel.ALL : request.channel();

        boolean wantsInApp = (channel == NotificationChannel.IN_APP || channel == NotificationChannel.ALL)
                && pref.isInAppEnabled();
        boolean wantsWebsocket = (channel == NotificationChannel.WEBSOCKET || channel == NotificationChannel.ALL)
                && pref.isWebsocketEnabled();
        boolean wantsEmail = (channel == NotificationChannel.EMAIL || channel == NotificationChannel.ALL)
                && pref.isEmailEnabled();

        if (request.type() == NotificationType.EXAM_REMINDER && !pref.isExamRemindersEnabled()) {
            wantsEmail = false;
            wantsWebsocket = false;
        }
        if (request.type() == NotificationType.RESULT_PUBLISHED && !pref.isResultAlertsEnabled()) {
            wantsEmail = false;
        }

        Notification notification = new Notification();
        notification.setRecipientId(request.recipientId());
        notification.setRecipientEmail(request.recipientEmail());
        notification.setType(request.type());
        notification.setTitle(request.title().trim());
        notification.setMessage(request.message().trim());
        notification.setReferenceType(request.referenceType());
        notification.setReferenceId(request.referenceId());
        notification.setChannel(channel);
        notification.setRead(false);

        Notification saved = wantsInApp || wantsWebsocket || wantsEmail
                ? notifications.save(notification)
                : notification;

        NotificationDtos.NotificationResponse response = toResponse(saved);

        if (wantsWebsocket && saved.getId() != null) {
            pushRealtimeNotification(request.recipientId(), response);
        }

        if (wantsEmail && request.recipientEmail() != null && !request.recipientEmail().isBlank()) {
            emailDeliveryService.sendEmailSync(saved.getId(), request.recipientEmail(), saved.getTitle(), saved.getMessage());
        }

        return response;
    }

    @Transactional
    public List<NotificationDtos.NotificationResponse> sendAnnouncement(NotificationDtos.AnnouncementRequest request) {
        NotificationChannel channel = request.sendEmail() ? NotificationChannel.ALL : NotificationChannel.IN_APP;
        List<NotificationDtos.NotificationResponse> created = new ArrayList<>();
        for (NotificationDtos.Recipient recipient : request.recipients()) {
            NotificationDtos.NotificationResponse response = send(new NotificationDtos.SendNotificationRequest(
                    recipient.userId(),
                    recipient.email(),
                    NotificationType.ANNOUNCEMENT,
                    request.title(),
                    request.message(),
                    "ANNOUNCEMENT",
                    null,
                    channel));
            created.add(response);
            if (!request.sendEmail()) {
                pushRealtimeNotification(recipient.userId(), response);
            }
        }
        try {
            messagingTemplate.convertAndSend("/topic/announcements",
                    new NotificationDtos.NotificationResponse(null, null, null, NotificationType.ANNOUNCEMENT,
                            request.title(), request.message(), "ANNOUNCEMENT", null, channel, false, null, Instant.now()));
        } catch (Exception exception) {
            log.debug("WebSocket announcement broadcast skipped: {}", exception.getMessage());
        }
        return created;
    }

    @Transactional
    public List<NotificationDtos.NotificationResponse> handleExamScheduled(NotificationDtos.ExamScheduledEventRequest request) {
        String startText = UTC_FORMATTER.format(request.startsAt());
        String durationPart = request.durationMinutes() != null ? " Duration: " + request.durationMinutes() + " minutes." : "";
        String title = "Exam Scheduled: " + request.examTitle();
        String message = "You have been assigned to \"" + request.examTitle()
                + "\" scheduled to start at " + startText + "." + durationPart
                + " Please log in a few minutes early and verify your connection.";

        List<Integer> offsets = (request.reminderMinutesBefore() == null || request.reminderMinutesBefore().isEmpty())
                ? List.of(defaultReminderMinutes)
                : request.reminderMinutesBefore();

        List<NotificationDtos.NotificationResponse> sent = new ArrayList<>();
        for (NotificationDtos.Recipient recipient : request.recipients()) {
            sent.add(send(new NotificationDtos.SendNotificationRequest(
                    recipient.userId(),
                    recipient.email(),
                    NotificationType.EXAM_SCHEDULED,
                    title,
                    message,
                    "EXAM",
                    request.examId(),
                    NotificationChannel.ALL)));

            for (Integer minutesBefore : offsets) {
                if (minutesBefore != null && minutesBefore > 0) {
                    scheduleReminderInternal(request.examId(), request.examTitle(),
                            recipient.userId(), recipient.email(), request.startsAt(), minutesBefore);
                }
            }
        }
        return sent;
    }

    @Transactional
    public NotificationDtos.NotificationResponse handleResultPublished(NotificationDtos.ResultPublishedEventRequest request) {
        StringBuilder message = new StringBuilder();
        message.append("Your result for \"").append(request.examTitle()).append("\" has been published.");
        if (request.obtainedMarks() != null && request.totalMarks() != null) {
            message.append(" Score: ").append(request.obtainedMarks()).append("/").append(request.totalMarks());
        }
        if (request.percentage() != null) {
            message.append(" (").append(request.percentage()).append("%)");
        }
        if (request.status() != null && !request.status().isBlank()) {
            message.append(" — Status: ").append(request.status()).append(".");
        }
        if (request.rankPosition() != null) {
            message.append(" Rank: #").append(request.rankPosition()).append(".");
        }

        return send(new NotificationDtos.SendNotificationRequest(
                request.studentId(),
                request.studentEmail(),
                NotificationType.RESULT_PUBLISHED,
                "Result Published: " + request.examTitle(),
                message.toString(),
                "RESULT",
                request.resultId(),
                NotificationChannel.ALL));
    }

    @Transactional
    public NotificationDtos.ReminderResponse scheduleReminder(NotificationDtos.ScheduleReminderRequest request) {
        ScheduledReminder reminder = scheduleReminderInternal(
                request.examId(),
                request.examTitle(),
                request.recipientId(),
                request.recipientEmail(),
                request.examStartsAt(),
                request.minutesBefore());
        return toReminderResponse(reminder);
    }

    @Transactional(readOnly = true)
    public List<NotificationDtos.ReminderResponse> listRemindersForExam(UUID examId) {
        return reminders.findByExamIdOrderByRemindAtAsc(examId).stream().map(this::toReminderResponse).toList();
    }

    @Transactional
    public int cancelRemindersForExam(UUID examId) {
        List<ScheduledReminder> examReminders = reminders.findByExamIdOrderByRemindAtAsc(examId);
        int cancelled = 0;
        for (ScheduledReminder reminder : examReminders) {
            if (reminder.getStatus() == ReminderStatus.PENDING) {
                reminder.setStatus(ReminderStatus.CANCELLED);
                cancelled++;
            }
        }
        reminders.saveAll(examReminders);
        return cancelled;
    }

    @Transactional(readOnly = true)
    public List<NotificationDtos.NotificationResponse> listMyNotifications(UUID userId, boolean unreadOnly) {
        List<Notification> items = unreadOnly
                ? notifications.findByRecipientIdAndReadFalseOrderByCreatedAtDesc(userId)
                : notifications.findByRecipientIdOrderByCreatedAtDesc(userId);
        return items.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public NotificationDtos.UnreadCountResponse unreadCount(UUID userId) {
        return new NotificationDtos.UnreadCountResponse(notifications.countByRecipientIdAndReadFalse(userId));
    }

    @Transactional
    public NotificationDtos.NotificationResponse markRead(UUID notificationId, UUID userId) {
        Notification notification = notifications.findById(notificationId)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found"));
        if (!notification.getRecipientId().equals(userId)) {
            throw new SecurityException("Notification does not belong to current user");
        }
        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(Instant.now());
            notification = notifications.save(notification);
        }
        return toResponse(notification);
    }

    @Transactional
    public int markAllRead(UUID userId) {
        return notifications.markAllAsRead(userId, Instant.now());
    }

    @Transactional
    public void deleteNotification(UUID notificationId, UUID userId) {
        Notification notification = notifications.findById(notificationId)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found"));
        if (!notification.getRecipientId().equals(userId)) {
            throw new SecurityException("Notification does not belong to current user");
        }
        notifications.delete(notification);
    }

    @Transactional(readOnly = true)
    public NotificationDtos.PreferenceResponse getPreferences(UUID userId) {
        return toPreferenceResponse(getOrCreateDefaultPreference(userId));
    }

    @Transactional
    public NotificationDtos.PreferenceResponse updatePreferences(UUID userId, NotificationDtos.PreferenceRequest request) {
        NotificationPreference pref = preferences.findById(userId).orElseGet(() -> {
            NotificationPreference created = new NotificationPreference();
            created.setUserId(userId);
            return created;
        });
        pref.setEmailEnabled(request.emailEnabled());
        pref.setInAppEnabled(request.inAppEnabled());
        pref.setWebsocketEnabled(request.websocketEnabled());
        pref.setExamRemindersEnabled(request.examRemindersEnabled());
        pref.setResultAlertsEnabled(request.resultAlertsEnabled());
        pref.setReminderMinutesBefore(request.reminderMinutesBefore());
        return toPreferenceResponse(preferences.save(pref));
    }

    @Transactional(readOnly = true)
    public List<NotificationDtos.EmailDeliveryLogResponse> listRecentEmailLogs() {
        return emailLogs.findTop100ByOrderByCreatedAtDesc().stream()
                .map(entry -> new NotificationDtos.EmailDeliveryLogResponse(
                        entry.getId(), entry.getNotificationId(), entry.getRecipientEmail(),
                        entry.getSubject(), entry.getStatus(), entry.getErrorMessage(),
                        entry.getAttemptCount(), entry.getCreatedAt(), entry.getSentAt()))
                .toList();
    }

    public void pushRealtimeNotification(UUID recipientId, NotificationDtos.NotificationResponse payload) {
        try {
            messagingTemplate.convertAndSendToUser(recipientId.toString(), "/queue/notifications", payload);
        } catch (Exception exception) {
            log.debug("WebSocket push failed for user {}: {}", recipientId, exception.getMessage());
        }
    }

    private ScheduledReminder scheduleReminderInternal(UUID examId, String examTitle, UUID recipientId,
                                                       String recipientEmail, Instant examStartsAt, int minutesBefore) {
        var existing = reminders.findByExamIdAndRecipientIdAndMinutesBefore(examId, recipientId, minutesBefore);
        if (existing.isPresent()) {
            return existing.get();
        }
        ScheduledReminder reminder = new ScheduledReminder();
        reminder.setExamId(examId);
        reminder.setExamTitle(examTitle.trim());
        reminder.setRecipientId(recipientId);
        reminder.setRecipientEmail(recipientEmail);
        reminder.setExamStartsAt(examStartsAt);
        reminder.setMinutesBefore(minutesBefore);
        Instant remindAt = examStartsAt.minusSeconds(minutesBefore * 60L);
        reminder.setRemindAt(remindAt);
        reminder.setStatus(ReminderStatus.PENDING);
        return reminders.save(reminder);
    }

    private NotificationPreference getOrCreateDefaultPreference(UUID userId) {
        return preferences.findById(userId).orElseGet(() -> {
            NotificationPreference pref = new NotificationPreference();
            pref.setUserId(userId);
            pref.setReminderMinutesBefore(defaultReminderMinutes);
            return pref;
        });
    }

    private NotificationDtos.NotificationResponse toResponse(Notification n) {
        return new NotificationDtos.NotificationResponse(
                n.getId(), n.getRecipientId(), n.getRecipientEmail(), n.getType(), n.getTitle(),
                n.getMessage(), n.getReferenceType(), n.getReferenceId(), n.getChannel(),
                n.isRead(), n.getReadAt(), n.getCreatedAt());
    }

    private NotificationDtos.PreferenceResponse toPreferenceResponse(NotificationPreference p) {
        return new NotificationDtos.PreferenceResponse(
                p.getUserId(), p.isEmailEnabled(), p.isInAppEnabled(), p.isWebsocketEnabled(),
                p.isExamRemindersEnabled(), p.isResultAlertsEnabled(), p.getReminderMinutesBefore(),
                p.getUpdatedAt());
    }

    private NotificationDtos.ReminderResponse toReminderResponse(ScheduledReminder r) {
        return new NotificationDtos.ReminderResponse(
                r.getId(), r.getExamId(), r.getExamTitle(), r.getRecipientId(), r.getRecipientEmail(),
                r.getExamStartsAt(), r.getRemindAt(), r.getMinutesBefore(), r.getStatus(),
                r.getSentAt(), r.getAttempts(), r.getLastError());
    }
}
