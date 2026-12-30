package com.smartassess.notification.repository;

import com.smartassess.notification.domain.ReminderStatus;
import com.smartassess.notification.domain.ScheduledReminder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ScheduledReminderRepository extends JpaRepository<ScheduledReminder, UUID> {
    List<ScheduledReminder> findByStatusAndRemindAtLessThanEqualOrderByRemindAtAsc(ReminderStatus status, Instant now);
    List<ScheduledReminder> findByExamIdOrderByRemindAtAsc(UUID examId);

    @Query("SELECT r FROM ScheduledReminder r WHERE r.examId = :examId AND r.recipientId = :recipientId AND r.minutesBefore = :minutesBefore")
    Optional<ScheduledReminder> findByExamIdAndRecipientIdAndMinutesBefore(
            @Param("examId") UUID examId,
            @Param("recipientId") UUID recipientId,
            @Param("minutesBefore") int minutesBefore);
}
