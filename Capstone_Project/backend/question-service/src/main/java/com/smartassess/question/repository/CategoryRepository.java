package com.smartassess.question.repository;

import com.smartassess.question.domain.QuestionCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CategoryRepository extends JpaRepository<QuestionCategory, UUID> {}
