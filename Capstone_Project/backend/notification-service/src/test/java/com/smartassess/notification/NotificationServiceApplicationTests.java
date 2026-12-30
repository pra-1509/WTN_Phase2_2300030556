package com.smartassess.notification;

import com.smartassess.notification.domain.EmailStatus;
import com.smartassess.notification.domain.NotificationType;
import com.smartassess.notification.domain.ReminderStatus;
import com.smartassess.notification.dto.NotificationDtos;
import com.smartassess.notification.service.NotificationService;
import com.smartassess.notification.service.ReminderSchedulerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class NotificationServiceApplicationTests {
    @Autowired NotificationService notificationService;
    @Autowired ReminderSchedulerService reminderSchedulerService;

    @Test
    void createsReadsAndLogsSkippedEmailForExamScheduledNotification() {
        UUID studentId = UUID.randomUUID();
        UUID examId = UUID.randomUUID();
        Instant startsAt = Instant.now().plus(2, ChronoUnit.HOURS);

        var created = notificationService.handleExamScheduled(new NotificationDtos.ExamScheduledEventRequest(
                examId, "Data Structures Midterm", startsAt, startsAt.plus(1, ChronoUnit.HOURS), 60,
                List.of(new NotificationDtos.Recipient(studentId, "student@smartassess.local")),
                List.of(30)));

        assertEquals(1, created.size());
        assertEquals(NotificationType.EXAM_SCHEDULED, created.get(0).type());
        assertFalse(created.get(0).read());
        assertEquals(1, notificationService.unreadCount(studentId).unreadCount());

        var read = notificationService.markRead(created.get(0).id(), studentId);
        assertTrue(read.read());
        assertEquals(0, notificationService.unreadCount(studentId).unreadCount());

        var reminders = notificationService.listRemindersForExam(examId);
        assertEquals(1, reminders.size());
        assertEquals(ReminderStatus.PENDING, reminders.get(0).status());

        var emailLogs = notificationService.listRecentEmailLogs();
        assertTrue(emailLogs.stream().anyMatch(log -> log.status() == EmailStatus.SKIPPED));
    }

    @Test
    void dispatchesDueRemindersAndResultPublishedAlerts() {
        UUID studentId = UUID.randomUUID();
        UUID examId = UUID.randomUUID();
        UUID resultId = UUID.randomUUID();

        notificationService.scheduleReminder(new NotificationDtos.ScheduleReminderRequest(
                examId, "Algorithms Quiz", studentId, "algo@smartassess.local",
                Instant.now().plus(5, ChronoUnit.MINUTES), 15));

        var dispatch = reminderSchedulerService.dispatchDueReminders();
        assertTrue(dispatch.sent() >= 1);

        var resultNotif = notificationService.handleResultPublished(new NotificationDtos.ResultPublishedEventRequest(
                resultId, examId, "Algorithms Quiz", studentId, "algo@smartassess.local",
                new BigDecimal("88.50"), new BigDecimal("100.00"), new BigDecimal("88.50"), "PASS", 2));

        assertEquals(NotificationType.RESULT_PUBLISHED, resultNotif.type());
        assertTrue(resultNotif.message().contains("88.50/100.00"));
        assertTrue(resultNotif.message().contains("Rank: #2"));
    }
}
