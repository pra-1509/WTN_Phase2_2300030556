package com.smartassess.assessment.controller;

import com.smartassess.assessment.domain.ReviewStatus;
import com.smartassess.assessment.domain.SubmissionStatus;
import com.smartassess.assessment.dto.AssessmentDtos;
import com.smartassess.assessment.service.AssessmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/assessment")
public class AssessmentController {
    private final AssessmentService assessmentService;

    public AssessmentController(AssessmentService assessmentService) {
        this.assessmentService = assessmentService;
    }

    @PostMapping("/answers")
    public ResponseEntity<AssessmentDtos.SavedAnswerResponse> saveAnswer(Authentication authentication,
                                                                          @Valid @RequestBody AssessmentDtos.SaveAnswerRequest request) {
        UUID studentId = UUID.fromString(authentication.getName());
        return ResponseEntity.ok(assessmentService.saveAnswer(request, studentId));
    }

    @GetMapping("/attempts/{attemptId}/answers")
    public List<AssessmentDtos.SavedAnswerResponse> recoverAnswers(Authentication authentication,
                                                                    @PathVariable UUID attemptId) {
        UUID requesterId = UUID.fromString(authentication.getName());
        boolean privileged = isFacultyOrAdmin(authentication);
        return assessmentService.recoverAnswers(attemptId, requesterId, privileged);
    }

    @PostMapping("/attempts/{attemptId}/evaluate")
    public Map<String, Object> evaluateAttempt(@PathVariable UUID attemptId,
                                               @RequestBody List<AssessmentDtos.ObjectiveEvaluationRequest> questions) {
        return assessmentService.evaluateAttemptObjective(attemptId, questions);
    }

    @PostMapping("/programming/submissions")
    public ResponseEntity<AssessmentDtos.ProgrammingSubmissionResponse> submitProgramming(Authentication authentication,
                                                                                           @Valid @RequestBody AssessmentDtos.ProgrammingSubmissionRequest request) {
        UUID studentId = UUID.fromString(authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(assessmentService.submitProgramming(request, studentId));
    }

    @PatchMapping("/programming/submissions/{submissionId}/evaluate")
    public AssessmentDtos.ProgrammingSubmissionResponse evaluateProgramming(
            @PathVariable UUID submissionId,
            @RequestBody ManualEvaluationRequest request) {
        return assessmentService.evaluateProgrammingManual(submissionId, request.score(), request.feedback(), request.status());
    }

    @GetMapping("/attempts/{attemptId}/programming/submissions")
    public List<AssessmentDtos.ProgrammingSubmissionResponse> listProgrammingSubmissions(Authentication authentication,
                                                                                          @PathVariable UUID attemptId) {
        UUID studentId = UUID.fromString(authentication.getName());
        return assessmentService.listProgrammingSubmissions(attemptId, studentId);
    }

    @PostMapping("/proctoring/events")
    public ResponseEntity<AssessmentDtos.ProctorEventResponse> recordProctorEvent(Authentication authentication,
                                                                                    @Valid @RequestBody AssessmentDtos.ProctorEventRequest request) {
        UUID studentId = UUID.fromString(authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(assessmentService.recordProctorEvent(request, studentId));
    }

    @GetMapping("/proctoring/attempts/{attemptId}/events")
    public List<AssessmentDtos.ProctorEventResponse> listProctorEvents(@PathVariable UUID attemptId) {
        return assessmentService.listProctorEvents(attemptId);
    }

    @GetMapping("/proctoring/exams/{examId}/events")
    public List<AssessmentDtos.ProctorEventResponse> listProctorEventsByExam(@PathVariable UUID examId) {
        return assessmentService.listProctorEventsByExam(examId);
    }

    @PatchMapping("/proctoring/events/{eventId}/review")
    public AssessmentDtos.ProctorEventResponse reviewProctorEvent(@PathVariable UUID eventId,
                                                                    @RequestBody ReviewProctorRequest request) {
        return assessmentService.reviewProctorEvent(eventId, request.reviewStatus());
    }

    private boolean isFacultyOrAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_FACULTY") || a.getAuthority().equals("ROLE_ADMIN"));
    }

    public record ReviewProctorRequest(ReviewStatus reviewStatus) {}
    public record ManualEvaluationRequest(BigDecimal score, String feedback, SubmissionStatus status) {}
}
