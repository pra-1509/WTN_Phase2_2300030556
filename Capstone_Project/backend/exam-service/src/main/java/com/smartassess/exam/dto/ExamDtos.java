package com.smartassess.exam.dto;

import com.smartassess.exam.domain.AttemptStatus;
import com.smartassess.exam.domain.ExamStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class ExamDtos {
    private ExamDtos() {}

    public record ExamQuestionRequest(@NotNull UUID questionId,
                                      @DecimalMin("0.01") BigDecimal marks) {}

    public record CreateExamRequest(@NotBlank String title,
                                    String description,
                                    @NotNull UUID subjectId,
                                    @Min(1) @Max(1440) int durationMinutes,
                                    @DecimalMin("0.01") BigDecimal totalMarks,
                                    @DecimalMin("0") BigDecimal passingMarks,
                                    boolean negativeMarking,
                                    @DecimalMin("0") BigDecimal negativeMarks,
                                    boolean randomizeQuestions,
                                    boolean randomizeOptions,
                                    @NotNull Instant startsAt,
                                    @NotNull Instant endsAt,
                                    @NotNull List<ExamQuestionRequest> questions,
                                    List<UUID> studentIds,
                                    List<UUID> batchIds) {}

    public record ExamResponse(UUID id, String title, String description, UUID subjectId,
                               int durationMinutes, BigDecimal totalMarks, BigDecimal passingMarks,
                               boolean negativeMarking, BigDecimal negativeMarks,
                               boolean randomizeQuestions, boolean randomizeOptions,
                               Instant startsAt, Instant endsAt, ExamStatus status,
                               List<ExamQuestionResponse> questions) {}

    public record ExamQuestionResponse(UUID questionId, int displayOrder, BigDecimal marks) {}

    public record AssignmentRequest(UUID studentId, UUID batchId) {
        public void validate() {
            if ((studentId == null) == (batchId == null)) throw new IllegalArgumentException("Provide exactly one studentId or batchId");
        }
    }

    public record AttemptResponse(UUID id, UUID examId, UUID studentId, AttemptStatus status,
                                  Instant startedAt, Instant deadlineAt, Instant submittedAt,
                                  Instant serverTime) {}
}
