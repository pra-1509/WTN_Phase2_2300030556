package com.smartassess.assessment.dto;

import com.smartassess.assessment.domain.ProctorSeverity;
import com.smartassess.assessment.domain.SubmissionStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public final class AssessmentDtos {
    private AssessmentDtos() {}

    public record SaveAnswerRequest(@NotNull UUID examId,
                                    @NotNull UUID attemptId,
                                    @NotNull UUID questionId,
                                    Set<UUID> selectedOptionIds,
                                    String answerText,
                                    boolean markedForReview) {}

    public record SavedAnswerResponse(UUID id, UUID attemptId, UUID questionId,
                                      Set<UUID> selectedOptionIds, String answerText,
                                      boolean markedForReview, Instant serverTime) {}

    public record ObjectiveEvaluationRequest(UUID questionId, BigDecimal marks,
                                             BigDecimal negativeMarks,
                                             Set<UUID> correctOptionIds,
                                             String questionType) {}

    public record ObjectiveEvaluationResult(UUID questionId, BigDecimal earnedMarks,
                                            boolean correct, boolean answered) {}

    public record ProgrammingSubmissionRequest(@NotNull UUID examId,
                                               @NotNull UUID attemptId,
                                               @NotNull UUID questionId,
                                               @NotNull @Size(max=20) String language,
                                               @NotNull @Size(max=100000) String sourceCode) {}

    public record ProgrammingSubmissionResponse(UUID id, SubmissionStatus status,
                                                int passedTestCases, int totalTestCases,
                                                BigDecimal score, String compileOutput,
                                                Instant serverTime) {}

    public record ProctorEventRequest(@NotNull UUID examId,
                                      @NotNull UUID attemptId,
                                      @NotNull String eventType,
                                      @NotNull ProctorSeverity severity,
                                      String details,
                                      Instant occurredAt) {}

    public record ProctorEventResponse(UUID id, UUID attemptId, String eventType,
                                       ProctorSeverity severity, String details,
                                       String reviewStatus, Instant occurredAt) {}
}
