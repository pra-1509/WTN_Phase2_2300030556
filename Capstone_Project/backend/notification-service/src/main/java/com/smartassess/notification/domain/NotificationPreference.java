package com.smartassess.notification.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notification_preferences")
public class NotificationPreference {
    @Id
    @Column(name = "user_id", nullable = false, columnDefinition = "CHAR(36)")
    private UUID userId;

    @Column(name = "email_enabled", nullable = false)
    private boolean emailEnabled = true;

    @Column(name = "in_app_enabled", nullable = false)
    private boolean inAppEnabled = true;

    @Column(name = "websocket_enabled", nullable = false)
    private boolean websocketEnabled = true;

    @Column(name = "exam_reminders_enabled", nullable = false)
    private boolean examRemindersEnabled = true;

    @Column(name = "result_alerts_enabled", nullable = false)
    private boolean resultAlertsEnabled = true;

    @Column(name = "reminder_minutes_before", nullable = false)
    private int reminderMinutesBefore = 30;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public boolean isEmailEnabled() { return emailEnabled; }
    public void setEmailEnabled(boolean emailEnabled) { this.emailEnabled = emailEnabled; }
    public boolean isInAppEnabled() { return inAppEnabled; }
    public void setInAppEnabled(boolean inAppEnabled) { this.inAppEnabled = inAppEnabled; }
    public boolean isWebsocketEnabled() { return websocketEnabled; }
    public void setWebsocketEnabled(boolean websocketEnabled) { this.websocketEnabled = websocketEnabled; }
    public boolean isExamRemindersEnabled() { return examRemindersEnabled; }
    public void setExamRemindersEnabled(boolean examRemindersEnabled) { this.examRemindersEnabled = examRemindersEnabled; }
    public boolean isResultAlertsEnabled() { return resultAlertsEnabled; }
    public void setResultAlertsEnabled(boolean resultAlertsEnabled) { this.resultAlertsEnabled = resultAlertsEnabled; }
    public int getReminderMinutesBefore() { return reminderMinutesBefore; }
    public void setReminderMinutesBefore(int reminderMinutesBefore) { this.reminderMinutesBefore = reminderMinutesBefore; }
    public Instant getUpdatedAt() { return updatedAt; }
}
