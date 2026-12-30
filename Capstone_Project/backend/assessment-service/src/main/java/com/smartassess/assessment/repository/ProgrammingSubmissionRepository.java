package com.smartassess.assessment.repository;

import com.smartassess.assessment.domain.ProgrammingSubmission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProgrammingSubmissionRepository extends JpaRepository<ProgrammingSubmission, UUID> {
    Optional<ProgrammingSubmission> findTopByAttemptIdAndQuestionIdOrderBySubmittedAtDesc(UUID attemptId, UUID questionId);
    List<ProgrammingSubmission> findByAttemptId(UUID attemptId);
}
