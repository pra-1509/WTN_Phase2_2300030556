package com.smartassess.question.dto;

import com.smartassess.question.domain.Difficulty;
import com.smartassess.question.domain.QuestionType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class QuestionDtos {
    private QuestionDtos() {}

    public record SubjectRequest(@NotBlank @Size(max=100) String name,
                                 @NotBlank @Size(max=20) String code) {}

    public record CategoryRequest(@NotBlank @Size(max=100) String name,
                                  @NotNull UUID subjectId) {}

    public record OptionRequest(@NotBlank @Size(max=10) String label,
                                @NotBlank @Size(max=1000) String text,
                                boolean correct) {}

    public record TestCaseRequest(@NotBlank String input,
                                  @NotBlank String expectedOutput,
                                  boolean hidden) {}

    public record QuestionRequest(@NotNull UUID subjectId,
                                  UUID categoryId,
                                  @NotNull QuestionType type,
                                  @NotNull Difficulty difficulty,
                                  @NotBlank String prompt,
                                  String explanation,
                                  @DecimalMin("0.01") BigDecimal marks,
                                  @DecimalMin("0") BigDecimal negativeMarks,
                                  boolean published,
                                  @Size(max=20) Set<@Size(max=50) String> tags,
                                  @Valid List<OptionRequest> options,
                                  @Valid List<TestCaseRequest> testCases) {}

    public record SubjectResponse(UUID id, String name, String code, boolean active) {}
    public record CategoryResponse(UUID id, String name, UUID subjectId, boolean active) {}

    public record OptionResponse(UUID id, String label, String text, boolean correct, int displayOrder) {}
    public record TestCaseResponse(UUID id, String input, String expectedOutput, boolean hidden, int displayOrder) {}
    public record QuestionResponse(UUID id, UUID subjectId, UUID categoryId, QuestionType type,
                                   Difficulty difficulty, String prompt, String explanation,
                                   BigDecimal marks, BigDecimal negativeMarks, boolean published,
                                   Set<String> tags, List<OptionResponse> options,
                                   List<TestCaseResponse> testCases) {}
}
