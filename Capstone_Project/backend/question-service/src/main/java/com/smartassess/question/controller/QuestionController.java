package com.smartassess.question.controller;

import com.smartassess.question.domain.Difficulty;
import com.smartassess.question.dto.QuestionDtos;
import com.smartassess.question.service.CsvImportService;
import com.smartassess.question.service.QuestionBankService;
import com.smartassess.question.service.SmartQuestionGeneratorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class QuestionController {
    private final QuestionBankService questionBank;
    private final CsvImportService csvImport;
    private final SmartQuestionGeneratorService questionGenerator;

    public QuestionController(QuestionBankService questionBank,
                              CsvImportService csvImport,
                              SmartQuestionGeneratorService questionGenerator) {
        this.questionBank = questionBank;
        this.csvImport = csvImport;
        this.questionGenerator = questionGenerator;
    }

    @GetMapping("/subjects")
    public List<QuestionDtos.SubjectResponse> listSubjects() { return questionBank.listSubjects(); }

    @PostMapping("/subjects")
    public ResponseEntity<QuestionDtos.SubjectResponse> createSubject(@Valid @RequestBody QuestionDtos.SubjectRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(questionBank.createSubject(request));
    }

    @GetMapping("/categories")
    public List<QuestionDtos.CategoryResponse> listCategories() { return questionBank.listCategories(); }

    @PostMapping("/categories")
    public ResponseEntity<QuestionDtos.CategoryResponse> createCategory(@Valid @RequestBody QuestionDtos.CategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(questionBank.createCategory(request));
    }

    @GetMapping("/questions")
    public List<QuestionDtos.QuestionResponse> listQuestions() { return questionBank.listQuestions(); }

    @GetMapping("/questions/sanitized")
    public List<QuestionDtos.QuestionResponse> listSanitized(
            @RequestParam(required = false) UUID subjectId,
            @RequestParam(required = false) List<UUID> ids) {
        return questionBank.listSanitizedQuestions(subjectId, ids);
    }

    @GetMapping("/questions/adaptive")
    public List<QuestionDtos.QuestionResponse> listAdaptive(
            @RequestParam UUID subjectId,
            @RequestParam(required = false) Difficulty difficulty,
            @RequestParam(defaultValue = "10") int limit) {
        return questionBank.listAdaptiveQuestions(subjectId, difficulty, limit);
    }

    @GetMapping("/questions/{id}")
    public QuestionDtos.QuestionResponse getQuestion(@PathVariable UUID id) { return questionBank.getQuestion(id); }

    @PostMapping("/questions")
    public ResponseEntity<QuestionDtos.QuestionResponse> createQuestion(Authentication authentication,
                                                                        @Valid @RequestBody QuestionDtos.QuestionRequest request) {
        UUID createdBy = UUID.fromString(authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(questionBank.createQuestion(request, createdBy));
    }

    @PutMapping("/questions/{id}")
    public QuestionDtos.QuestionResponse updateQuestion(@PathVariable UUID id,
                                                        @Valid @RequestBody QuestionDtos.QuestionRequest request) {
        return questionBank.updateQuestion(id, request);
    }

    @PostMapping("/questions/generate-draft")
    public List<SmartQuestionGeneratorService.DraftQuestion> generateDrafts(
            @Valid @RequestBody GenerateDraftRequest request) {
        return questionGenerator.generateDrafts(request.subjectId(), request.topic(), request.difficulty(), request.count());
    }

    public record GenerateDraftRequest(UUID subjectId, String topic, Difficulty difficulty, int count) {}

    @DeleteMapping("/questions/{id}")
    public ResponseEntity<Void> deleteQuestion(@PathVariable UUID id) {
        questionBank.deleteQuestion(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value="/questions/import", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Integer> importQuestions(Authentication authentication,
                                                   @RequestParam("file") MultipartFile file) {
        UUID createdBy = UUID.fromString(authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(csvImport.importCsv(file, createdBy));
    }
}
