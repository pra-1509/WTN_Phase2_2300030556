package com.smartassess.result.repository;

import com.smartassess.result.domain.SubjectPerformance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubjectPerformanceRepository extends JpaRepository<SubjectPerformance, UUID> {
    Optional<SubjectPerformance> findByStudentIdAndSubjectId(UUID studentId, UUID subjectId);
    List<SubjectPerformance> findByStudentId(UUID studentId);
}
