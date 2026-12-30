package com.smartassess.result.dto;

import com.smartassess.result.domain.ResultStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class ResultDtos {
    private ResultDtos() {}

    public record GenerateResultRequest(@NotNull UUID examId,
                                        @NotNull UUID attemptId,
                                        @NotNull UUID studentId,
                                        @NotNull UUID subjectId,
                                        @DecimalMin("0") BigDecimal totalMarks,
                                        @DecimalMin("0") BigDecimal obtainedMarks,
                                        @DecimalMin("0") BigDecimal passingMarks) {}

    public record ResultResponse(UUID id, UUID examId, UUID attemptId, UUID studentId,
                                 UUID subjectId, BigDecimal totalMarks, BigDecimal obtainedMarks,
                                 BigDecimal percentage, BigDecimal passingMarks, ResultStatus status,
                                 Integer rankPosition, boolean published, Instant generatedAt) {}

    public record SubjectPerformanceResponse(UUID subjectId, int examCount,
                                             BigDecimal averagePercentage,
                                             BigDecimal highestPercentage,
                                             BigDecimal weakTopicScore) {}
}
