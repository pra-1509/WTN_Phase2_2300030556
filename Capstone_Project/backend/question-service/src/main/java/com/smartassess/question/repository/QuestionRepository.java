package com.smartassess.question.repository;

import com.smartassess.question.domain.Difficulty;
import com.smartassess.question.domain.Question;
import com.smartassess.question.domain.QuestionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface QuestionRepository extends JpaRepository<Question, UUID> {
    Page<Question> findBySubjectIdAndType(UUID subjectId, QuestionType type, Pageable pageable);
    List<Question> findBySubjectIdAndPublishedTrue(UUID subjectId);
    List<Question> findBySubjectIdAndDifficultyAndPublishedTrue(UUID subjectId, Difficulty difficulty);
}
