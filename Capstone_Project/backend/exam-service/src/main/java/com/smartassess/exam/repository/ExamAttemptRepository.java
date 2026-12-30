package com.smartassess.exam.repository;

import com.smartassess.exam.domain.ExamAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExamAttemptRepository extends JpaRepository<ExamAttempt, UUID> {
    Optional<ExamAttempt> findByExamIdAndStudentId(UUID examId, UUID studentId);
    List<ExamAttempt> findByStudentIdOrderByStartedAtDesc(UUID studentId);
    List<ExamAttempt> findByExamIdOrderByStartedAtDesc(UUID examId);
}
