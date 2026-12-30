package com.smartassess.result.repository;

import com.smartassess.result.domain.ExamResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExamResultRepository extends JpaRepository<ExamResult, UUID> {
    Optional<ExamResult> findByAttemptId(UUID attemptId);
    List<ExamResult> findByExamIdAndPublishedTrueOrderByObtainedMarksDesc(UUID examId);
    List<ExamResult> findByExamIdOrderByObtainedMarksDesc(UUID examId);
    List<ExamResult> findByStudentIdAndPublishedTrue(UUID studentId);
    List<ExamResult> findByPublishedTrue();
}
