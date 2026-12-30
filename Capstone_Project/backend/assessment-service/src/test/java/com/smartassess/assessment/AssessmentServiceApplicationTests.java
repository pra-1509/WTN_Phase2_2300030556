package com.smartassess.assessment;

import com.smartassess.assessment.dto.AssessmentDtos;
import com.smartassess.assessment.service.AssessmentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class AssessmentServiceApplicationTests {
    @Autowired AssessmentService assessmentService;

    @Test
    void savesAndRecoversMarkedAnswer() {
        UUID studentId = UUID.randomUUID();
        UUID attemptId = UUID.randomUUID();
        UUID examId = UUID.randomUUID();
        UUID questionId = UUID.randomUUID();
        UUID optionId = UUID.randomUUID();

        AssessmentDtos.SavedAnswerResponse saved = assessmentService.saveAnswer(
                new AssessmentDtos.SaveAnswerRequest(examId, attemptId, questionId,
                        Set.of(optionId), null, true), studentId);

        assertTrue(saved.markedForReview());
        assertEquals(Set.of(optionId), saved.selectedOptionIds());
        assertEquals(1, assessmentService.recoverAnswers(attemptId, studentId).size());
    }

    @Test
    void evaluatesCorrectIncorrectAndUnansweredObjectiveQuestions() {
        UUID questionId = UUID.randomUUID();
        UUID correctOption = UUID.randomUUID();
        UUID wrongOption = UUID.randomUUID();

        AssessmentDtos.ObjectiveEvaluationRequest request = new AssessmentDtos.ObjectiveEvaluationRequest(
                questionId, new BigDecimal("2.00"), new BigDecimal("0.50"), Set.of(correctOption), "SINGLE_CHOICE");

        AssessmentDtos.ObjectiveEvaluationResult correct = assessmentService.evaluateObjective(request, Set.of(correctOption));
        AssessmentDtos.ObjectiveEvaluationResult incorrect = assessmentService.evaluateObjective(request, Set.of(wrongOption));
        AssessmentDtos.ObjectiveEvaluationResult unanswered = assessmentService.evaluateObjective(request, Set.of());

        assertTrue(correct.correct());
        assertEquals(new BigDecimal("2.00"), correct.earnedMarks());
        assertFalse(incorrect.correct());
        assertEquals(new BigDecimal("-0.50"), incorrect.earnedMarks());
        assertFalse(unanswered.answered());
    }

    @Test
    void rejectsUnsupportedProgrammingLanguage() {
        assertThrows(IllegalArgumentException.class, () -> assessmentService.submitProgramming(
                new AssessmentDtos.ProgrammingSubmissionRequest(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                        "RUBY", "puts 'hello'"), UUID.randomUUID()));
    }
}
