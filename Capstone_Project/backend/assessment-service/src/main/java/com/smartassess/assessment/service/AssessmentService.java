package com.smartassess.assessment.service;

import com.smartassess.assessment.domain.ProctorSeverity;
import com.smartassess.assessment.domain.ProctoringEvent;
import com.smartassess.assessment.domain.ProgrammingSubmission;
import com.smartassess.assessment.domain.ReviewStatus;
import com.smartassess.assessment.domain.StudentAnswer;
import com.smartassess.assessment.domain.SubmissionStatus;
import com.smartassess.assessment.dto.AssessmentDtos;
import com.smartassess.assessment.repository.ProctoringEventRepository;
import com.smartassess.assessment.repository.ProgrammingSubmissionRepository;
import com.smartassess.assessment.repository.StudentAnswerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AssessmentService {
    private final StudentAnswerRepository answers;
    private final ProgrammingSubmissionRepository programmingSubmissions;
    private final ProctoringEventRepository proctoringEvents;

    public AssessmentService(StudentAnswerRepository answers,
                             ProgrammingSubmissionRepository programmingSubmissions,
                             ProctoringEventRepository proctoringEvents) {
        this.answers = answers;
        this.programmingSubmissions = programmingSubmissions;
        this.proctoringEvents = proctoringEvents;
    }

    @Transactional
    public AssessmentDtos.SavedAnswerResponse saveAnswer(AssessmentDtos.SaveAnswerRequest request, UUID studentId) {
        if (request.selectedOptionIds() == null && request.answerText() == null) {
            throw new IllegalArgumentException("An answer or selected option is required");
        }

        StudentAnswer answer = answers.findByAttemptIdAndQuestionId(request.attemptId(), request.questionId())
                .orElseGet(StudentAnswer::new);
        answer.setAttemptId(request.attemptId());
        answer.setExamId(request.examId());
        answer.setStudentId(studentId);
        answer.setQuestionId(request.questionId());
        answer.setSelectedOptionIds(request.selectedOptionIds() == null ? null
                : request.selectedOptionIds().stream().map(UUID::toString).sorted().collect(Collectors.joining(",")));
        answer.setAnswerText(request.answerText());
        answer.setMarkedForReview(request.markedForReview());

        StudentAnswer saved = answers.save(answer);
        Set<UUID> selected = parseOptionIds(saved.getSelectedOptionIds());
        return new AssessmentDtos.SavedAnswerResponse(saved.getId(), saved.getAttemptId(), saved.getQuestionId(),
                selected, saved.getAnswerText(), saved.isMarkedForReview(), Instant.now());
    }

    @Transactional(readOnly=true)
    public List<AssessmentDtos.SavedAnswerResponse> recoverAnswers(UUID attemptId, UUID requesterId, boolean privileged) {
        return answers.findByAttemptId(attemptId).stream()
                .filter(answer -> privileged || answer.getStudentId().equals(requesterId))
                .map(answer -> new AssessmentDtos.SavedAnswerResponse(answer.getId(), answer.getAttemptId(), answer.getQuestionId(),
                        parseOptionIds(answer.getSelectedOptionIds()), answer.getAnswerText(), answer.isMarkedForReview(), Instant.now()))
                .toList();
    }

    @Transactional(readOnly=true)
    public List<AssessmentDtos.SavedAnswerResponse> recoverAnswers(UUID attemptId, UUID studentId) {
        return recoverAnswers(attemptId, studentId, false);
    }

    public AssessmentDtos.ObjectiveEvaluationResult evaluateObjective(
            AssessmentDtos.ObjectiveEvaluationRequest request, Set<UUID> selectedOptionIds) {
        Set<UUID> selected = selectedOptionIds == null ? Set.of() : selectedOptionIds;
        if (selected.isEmpty()) {
            return new AssessmentDtos.ObjectiveEvaluationResult(request.questionId(), BigDecimal.ZERO, false, false);
        }

        Set<UUID> correct = request.correctOptionIds() == null ? Set.of() : request.correctOptionIds();
        if (selected.equals(correct)) {
            return new AssessmentDtos.ObjectiveEvaluationResult(request.questionId(), request.marks(), true, true);
        }

        BigDecimal negative = request.negativeMarks() == null ? BigDecimal.ZERO : request.negativeMarks();
        return new AssessmentDtos.ObjectiveEvaluationResult(request.questionId(), negative.negate(), false, true);
    }

    @Transactional
    public AssessmentDtos.ProgrammingSubmissionResponse submitProgramming(
            AssessmentDtos.ProgrammingSubmissionRequest request, UUID studentId) {
        String language = request.language().trim().toUpperCase();
        if (!Set.of("JAVA", "PYTHON", "CPP", "C++").contains(language)) {
            throw new IllegalArgumentException("Unsupported programming language");
        }

        ProgrammingSubmission submission = new ProgrammingSubmission();
        submission.setAttemptId(request.attemptId());
        submission.setExamId(request.examId());
        submission.setStudentId(studentId);
        submission.setQuestionId(request.questionId());
        submission.setLanguage(language);
        submission.setSourceCode(request.sourceCode());
        submission.setStatus(SubmissionStatus.QUEUED);
        ProgrammingSubmission saved = programmingSubmissions.save(submission);

        return new AssessmentDtos.ProgrammingSubmissionResponse(saved.getId(), saved.getStatus(),
                saved.getPassedTestCases(), saved.getTotalTestCases(), saved.getScore(),
                saved.getCompileOutput(), Instant.now());
    }

    @Transactional(readOnly=true)
    public List<AssessmentDtos.ProgrammingSubmissionResponse> listProgrammingSubmissions(UUID attemptId, UUID studentId) {
        return programmingSubmissions.findByAttemptId(attemptId).stream()
                .filter(submission -> submission.getStudentId().equals(studentId))
                .map(submission -> new AssessmentDtos.ProgrammingSubmissionResponse(submission.getId(), submission.getStatus(),
                        submission.getPassedTestCases(), submission.getTotalTestCases(), submission.getScore(),
                        submission.getCompileOutput(), Instant.now()))
                .toList();
    }

    @Transactional
    public AssessmentDtos.ProctorEventResponse recordProctorEvent(AssessmentDtos.ProctorEventRequest request, UUID studentId) {
        if (!Set.of("TAB_SWITCH", "WINDOW_BLUR", "WEBCAM_MULTI_FACE", "WEBCAM_NO_FACE", "WEBCAM_CONSENT_WITHDRAWN")
                .contains(request.eventType().toUpperCase())) {
            throw new IllegalArgumentException("Unsupported proctoring event type");
        }

        ProctoringEvent event = new ProctoringEvent();
        event.setAttemptId(request.attemptId());
        event.setExamId(request.examId());
        event.setStudentId(studentId);
        event.setEventType(request.eventType().toUpperCase());
        event.setSeverity(request.severity() == null ? ProctorSeverity.LOW : request.severity());
        event.setDetails(request.details());
        event.setOccurredAt(request.occurredAt() == null ? Instant.now() : request.occurredAt());

        ProctoringEvent saved = proctoringEvents.save(event);
        return new AssessmentDtos.ProctorEventResponse(saved.getId(), saved.getAttemptId(), saved.getEventType(),
                saved.getSeverity(), saved.getDetails(), saved.getReviewStatus().name(), saved.getOccurredAt());
    }

    @Transactional(readOnly=true)
    public List<AssessmentDtos.ProctorEventResponse> listProctorEvents(UUID attemptId) {
        return proctoringEvents.findByAttemptIdOrderByOccurredAtDesc(attemptId).stream()
                .map(event -> new AssessmentDtos.ProctorEventResponse(event.getId(), event.getAttemptId(), event.getEventType(),
                        event.getSeverity(), event.getDetails(), event.getReviewStatus().name(), event.getOccurredAt()))
                .toList();
    }

    @Transactional(readOnly=true)
    public List<AssessmentDtos.ProctorEventResponse> listProctorEventsByExam(UUID examId) {
        return proctoringEvents.findByExamIdOrderByOccurredAtDesc(examId).stream()
                .map(event -> new AssessmentDtos.ProctorEventResponse(event.getId(), event.getAttemptId(), event.getEventType(),
                        event.getSeverity(), event.getDetails(), event.getReviewStatus().name(), event.getOccurredAt()))
                .toList();
    }

    @Transactional
    public AssessmentDtos.ProctorEventResponse reviewProctorEvent(UUID eventId, ReviewStatus reviewStatus) {
        ProctoringEvent event = proctoringEvents.findById(eventId)
                .orElseThrow(() -> new IllegalArgumentException("Proctoring event not found"));
        event.setReviewStatus(reviewStatus);
        ProctoringEvent saved = proctoringEvents.save(event);
        return new AssessmentDtos.ProctorEventResponse(saved.getId(), saved.getAttemptId(), saved.getEventType(),
                saved.getSeverity(), saved.getDetails(), saved.getReviewStatus().name(), saved.getOccurredAt());
    }

    @Transactional
    public AssessmentDtos.ProgrammingSubmissionResponse evaluateProgrammingManual(UUID submissionId, BigDecimal score,
                                                                                    String feedback, SubmissionStatus status) {
        ProgrammingSubmission submission = programmingSubmissions.findById(submissionId)
                .orElseThrow(() -> new IllegalArgumentException("Programming submission not found"));
        submission.setScore(score == null ? BigDecimal.ZERO : score.max(BigDecimal.ZERO));
        if (feedback != null) submission.setCompileOutput(feedback);
        submission.setStatus(status == null ? SubmissionStatus.PASSED : status);
        ProgrammingSubmission saved = programmingSubmissions.save(submission);
        return new AssessmentDtos.ProgrammingSubmissionResponse(saved.getId(), saved.getStatus(),
                saved.getPassedTestCases(), saved.getTotalTestCases(), saved.getScore(),
                saved.getCompileOutput(), Instant.now());
    }

    @Transactional(readOnly=true)
    public Map<String, Object> evaluateAttemptObjective(UUID attemptId, List<AssessmentDtos.ObjectiveEvaluationRequest> questions) {
        Map<UUID, StudentAnswer> answerMap = answers.findByAttemptId(attemptId).stream()
                .collect(Collectors.toMap(StudentAnswer::getQuestionId, a -> a, (a, b) -> b));
        BigDecimal totalEarned = BigDecimal.ZERO;
        int correctCount = 0;
        int answeredCount = 0;
        List<AssessmentDtos.ObjectiveEvaluationResult> details = new ArrayList<>();
        for (AssessmentDtos.ObjectiveEvaluationRequest question : questions) {
            StudentAnswer answer = answerMap.get(question.questionId());
            Set<UUID> selected = answer == null ? Set.of() : parseOptionIds(answer.getSelectedOptionIds());
            AssessmentDtos.ObjectiveEvaluationResult result = evaluateObjective(question, selected);
            totalEarned = totalEarned.add(result.earnedMarks());
            if (result.correct()) correctCount++;
            if (result.answered()) answeredCount++;
            details.add(result);
        }
        return Map.of(
                "attemptId", attemptId,
                "totalEarned", totalEarned.max(BigDecimal.ZERO),
                "rawEarned", totalEarned,
                "correctCount", correctCount,
                "answeredCount", answeredCount,
                "totalQuestions", questions.size(),
                "details", details);
    }

    private Set<UUID> parseOptionIds(String value) {
        if (value == null || value.isBlank()) return Set.of();
        return Arrays.stream(value.split(",")).map(UUID::fromString).collect(Collectors.toSet());
    }
}
