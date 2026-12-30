package com.smartassess.assessment.repository;

import com.smartassess.assessment.domain.StudentAnswer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentAnswerRepository extends JpaRepository<StudentAnswer, UUID> {
    Optional<StudentAnswer> findByAttemptIdAndQuestionId(UUID attemptId, UUID questionId);
    List<StudentAnswer> findByAttemptId(UUID attemptId);
}
