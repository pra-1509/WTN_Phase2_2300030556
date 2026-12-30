package com.smartassess.auth.repository;

import com.smartassess.auth.domain.StudentBatch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StudentBatchRepository extends JpaRepository<StudentBatch, UUID> {
    boolean existsByCodeIgnoreCase(String code);
    List<StudentBatch> findByDepartmentId(UUID departmentId);
    List<StudentBatch> findByStudentIdsContaining(UUID studentId);
}
