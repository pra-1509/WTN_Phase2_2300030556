package com.smartassess.exam.repository;

import com.smartassess.exam.domain.ExamAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ExamAssignmentRepository extends JpaRepository<ExamAssignment, UUID> {
    Optional<ExamAssignment> findByExamIdAndStudentId(UUID examId, UUID studentId);
}
