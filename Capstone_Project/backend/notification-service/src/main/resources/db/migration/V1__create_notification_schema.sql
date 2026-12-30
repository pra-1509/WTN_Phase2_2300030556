CREATE TABLE notifications (
    id CHAR(36) NOT NULL PRIMARY KEY,
    recipient_id CHAR(36) NOT NULL,
    recipient_email VARCHAR(255),
    type VARCHAR(40) NOT NULL,
    title VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    reference_type VARCHAR(50),
    reference_id CHAR(36),
    channel VARCHAR(20) NOT NULL DEFAULT 'ALL',
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    read_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_notifications_recipient (recipient_id),
    INDEX idx_notifications_unread (recipient_id, is_read),
    INDEX idx_notifications_type (type),
    INDEX idx_notifications_created (created_at)
);

CREATE TABLE notification_preferences (
    user_id CHAR(36) NOT NULL PRIMARY KEY,
    email_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    in_app_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    websocket_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    exam_reminders_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    result_alerts_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    reminder_minutes_before INT NOT NULL DEFAULT 30,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE scheduled_reminders (
    id CHAR(36) NOT NULL PRIMARY KEY,
    exam_id CHAR(36) NOT NULL,
    exam_title VARCHAR(200) NOT NULL,
    recipient_id CHAR(36) NOT NULL,
    recipient_email VARCHAR(255),
    exam_starts_at TIMESTAMP NOT NULL,
    remind_at TIMESTAMP NOT NULL,
    minutes_before INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    sent_at TIMESTAMP NULL,
    attempts INT NOT NULL DEFAULT 0,
    last_error VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_reminder_exam_recipient_offset (exam_id, recipient_id, minutes_before),
    INDEX idx_reminders_due (status, remind_at),
    INDEX idx_reminders_exam (exam_id)
);

CREATE TABLE email_delivery_logs (
    id CHAR(36) NOT NULL PRIMARY KEY,
    notification_id CHAR(36),
    recipient_email VARCHAR(255) NOT NULL,
    subject VARCHAR(255) NOT NULL,
    status VARCHAR(20) NOT NULL,
    error_message VARCHAR(1000),
    attempt_count INT NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sent_at TIMESTAMP NULL,
    INDEX idx_email_logs_notification (notification_id),
    INDEX idx_email_logs_status (status),
    CONSTRAINT fk_email_log_notification FOREIGN KEY (notification_id) REFERENCES notifications(id) ON DELETE SET NULL
);
