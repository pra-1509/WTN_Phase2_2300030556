package com.smartassess.assessment.repository;

import com.smartassess.assessment.domain.ProctoringEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ProctoringEventRepository extends JpaRepository<ProctoringEvent, UUID> {
    List<ProctoringEvent> findByAttemptIdOrderByOccurredAtDesc(UUID attemptId);
    List<ProctoringEvent> findByExamIdOrderByOccurredAtDesc(UUID examId);
}
