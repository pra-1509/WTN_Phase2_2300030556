package com.smartassess.notification.service;

import com.smartassess.notification.domain.NotificationChannel;
import com.smartassess.notification.domain.NotificationType;
import com.smartassess.notification.domain.ReminderStatus;
import com.smartassess.notification.domain.ScheduledReminder;
import com.smartassess.notification.dto.NotificationDtos;
import com.smartassess.notification.repository.ScheduledReminderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ReminderSchedulerService {
    private static final Logger log = LoggerFactory.getLogger(ReminderSchedulerService.class);
    private static final DateTimeFormatter UTC_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'").withZone(ZoneOffset.UTC);

    private final ScheduledReminderRepository reminders;
    private final NotificationService notificationService;
    private final boolean enabled;
    private final int maxAttempts;

    public ReminderSchedulerService(ScheduledReminderRepository reminders,
                                    NotificationService notificationService,
                                    @Value("${app.reminders.enabled:true}") boolean enabled,
                                    @Value("${app.reminders.max-attempts:3}") int maxAttempts) {
        this.reminders = reminders;
        this.notificationService = notificationService;
        this.enabled = enabled;
        this.maxAttempts = maxAttempts;
    }

    @Scheduled(fixedDelayString = "${app.reminders.poll-interval-ms:30000}")
    public void scheduledPoll() {
        if (!enabled) {
            return;
        }
        NotificationDtos.DispatchSummaryResponse summary = dispatchDueReminders();
        if (summary.processed() > 0) {
            log.info("Dispatched exam reminders: processed={} sent={} failed={}",
                    summary.processed(), summary.sent(), summary.failed());
        }
    }

    @Transactional
    public NotificationDtos.DispatchSummaryResponse dispatchDueReminders() {
        Instant now = Instant.now();
        List<ScheduledReminder> due = reminders.findByStatusAndRemindAtLessThanEqualOrderByRemindAtAsc(
                ReminderStatus.PENDING, now);
        int sent = 0;
        int failed = 0;

        for (ScheduledReminder reminder : due) {
            try {
                reminder.setAttempts(reminder.getAttempts() + 1);
                String title = "Reminder: " + reminder.getExamTitle() + " starts soon";
                String message = "Your examination \"" + reminder.getExamTitle()
                        + "\" starts at " + UTC_FORMATTER.format(reminder.getExamStartsAt())
                        + " (in approximately " + reminder.getMinutesBefore() + " minutes). "
                        + "Ensure your environment is ready before the timer begins.";

                notificationService.send(new NotificationDtos.SendNotificationRequest(
                        reminder.getRecipientId(),
                        reminder.getRecipientEmail(),
                        NotificationType.EXAM_REMINDER,
                        title,
                        message,
                        "EXAM",
                        reminder.getExamId(),
                        NotificationChannel.ALL));

                reminder.setStatus(ReminderStatus.SENT);
                reminder.setSentAt(now);
                reminder.setLastError(null);
                sent++;
            } catch (Exception exception) {
                failed++;
                reminder.setLastError(truncate(exception.getMessage(), 480));
                if (reminder.getAttempts() >= maxAttempts) {
                    reminder.setStatus(ReminderStatus.FAILED);
                }
                log.warn("Failed to dispatch reminder {}: {}", reminder.getId(), exception.getMessage());
            }
            reminders.save(reminder);
        }

        return new NotificationDtos.DispatchSummaryResponse(due.size(), sent, failed);
    }

    private String truncate(String value, int maxLen) {
        if (value == null) return null;
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
    }
}
