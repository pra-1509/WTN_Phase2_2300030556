package com.smartassess.exam.repository;

import com.smartassess.exam.domain.Examination;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ExaminationRepository extends JpaRepository<Examination, UUID> {}
