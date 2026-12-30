package com.smartassess.exam.controller;

import com.smartassess.exam.dto.ExamDtos;
import com.smartassess.exam.service.ExamService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/exams")
public class ExamController {
    private final ExamService examService;

    public ExamController(ExamService examService) {
        this.examService = examService;
    }

    @PostMapping
    public ResponseEntity<ExamDtos.ExamResponse> createExam(Authentication authentication,
                                                            @Valid @RequestBody ExamDtos.CreateExamRequest request) {
        UUID createdBy = UUID.fromString(authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(examService.createExam(request, createdBy));
    }

    @GetMapping
    public List<ExamDtos.ExamResponse> listExams() {
        return examService.listExams();
    }

    @GetMapping("/{id}")
    public ExamDtos.ExamResponse getExam(@PathVariable UUID id) {
        return examService.getExam(id);
    }

    @PostMapping("/{examId}/assign/{studentId}")
    public ResponseEntity<Void> assignStudent(@PathVariable UUID examId, @PathVariable UUID studentId) {
        examService.assignStudent(examId, studentId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{examId}/attempt")
    public ExamDtos.AttemptResponse startAttempt(@PathVariable UUID examId, Authentication authentication) {
        UUID studentId = UUID.fromString(authentication.getName());
        return examService.startAttempt(examId, studentId);
    }

    @GetMapping("/attempts/me")
    public List<ExamDtos.AttemptResponse> myAttempts(Authentication authentication) {
        UUID studentId = UUID.fromString(authentication.getName());
        return examService.listMyAttempts(studentId);
    }

    @GetMapping("/{examId}/attempts")
    public List<ExamDtos.AttemptResponse> examAttempts(@PathVariable UUID examId) {
        return examService.listExamAttempts(examId);
    }

    @PostMapping("/{examId}/submit")
    public ExamDtos.AttemptResponse submitAttempt(@PathVariable UUID examId, Authentication authentication) {
        UUID studentId = UUID.fromString(authentication.getName());
        return examService.submitAttempt(examId, studentId);
    }
}
