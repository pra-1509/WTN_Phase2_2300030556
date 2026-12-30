package com.smartassess.notification.repository;

import com.smartassess.notification.domain.EmailDeliveryLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EmailDeliveryLogRepository extends JpaRepository<EmailDeliveryLog, UUID> {
    List<EmailDeliveryLog> findTop100ByOrderByCreatedAtDesc();
    List<EmailDeliveryLog> findByNotificationId(UUID notificationId);
}
