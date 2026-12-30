package com.smartassess.exam.service;

import com.smartassess.exam.domain.AttemptStatus;
import com.smartassess.exam.domain.ExamAssignment;
import com.smartassess.exam.domain.ExamAttempt;
import com.smartassess.exam.domain.ExamQuestion;
import com.smartassess.exam.domain.ExamStatus;
import com.smartassess.exam.domain.Examination;
import com.smartassess.exam.dto.ExamDtos;
import com.smartassess.exam.repository.ExamAssignmentRepository;
import com.smartassess.exam.repository.ExamAttemptRepository;
import com.smartassess.exam.repository.ExaminationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Service
public class ExamService {
    private final ExaminationRepository examinations;
    private final ExamAssignmentRepository assignments;
    private final ExamAttemptRepository attempts;
    private final ExamNotificationClient notificationClient;

    public ExamService(ExaminationRepository examinations,
                       ExamAssignmentRepository assignments,
                       ExamAttemptRepository attempts,
                       ExamNotificationClient notificationClient) {
        this.examinations = examinations;
        this.assignments = assignments;
        this.attempts = attempts;
        this.notificationClient = notificationClient;
    }

    @Transactional
    public ExamDtos.ExamResponse createExam(ExamDtos.CreateExamRequest request, UUID createdBy) {
        Instant now = Instant.now();
        if (!request.endsAt().isAfter(request.startsAt())) throw new IllegalArgumentException("End time must be after start time");
        if (request.passingMarks().compareTo(request.totalMarks()) > 0) throw new IllegalArgumentException("Passing marks cannot exceed total marks");
        if (request.negativeMarking() && request.negativeMarks().signum() < 0) throw new IllegalArgumentException("Negative marks cannot be negative");
        if (request.questions() == null || request.questions().isEmpty()) throw new IllegalArgumentException("Examination requires at least one question");

        Examination exam = new Examination();
        exam.setTitle(request.title().trim());
        exam.setDescription(request.description());
        exam.setSubjectId(request.subjectId());
        exam.setDurationMinutes(request.durationMinutes());
        exam.setTotalMarks(request.totalMarks());
        exam.setPassingMarks(request.passingMarks());
        exam.setNegativeMarking(request.negativeMarking());
        exam.setNegativeMarks(request.negativeMarking() ? request.negativeMarks() : java.math.BigDecimal.ZERO);
        exam.setRandomizeQuestions(request.randomizeQuestions());
        exam.setRandomizeOptions(request.randomizeOptions());
        exam.setStartsAt(request.startsAt());
        exam.setEndsAt(request.endsAt());
        exam.setStatus(request.startsAt().isAfter(now) ? ExamStatus.SCHEDULED : ExamStatus.ACTIVE);
        exam.setCreatedBy(createdBy);

        List<ExamDtos.ExamQuestionRequest> questionRequests = new ArrayList<>(request.questions());
        if (request.randomizeQuestions()) Collections.shuffle(questionRequests);
        for (int index = 0; index < questionRequests.size(); index++) {
            ExamDtos.ExamQuestionRequest questionRequest = questionRequests.get(index);
            ExamQuestion question = new ExamQuestion();
            question.setExam(exam);
            question.setQuestionId(questionRequest.questionId());
            question.setDisplayOrder(index);
            question.setMarks(questionRequest.marks());
            exam.getQuestions().add(question);
        }

        if (request.studentIds() != null) {
            for (UUID studentId : request.studentIds()) {
                ExamAssignment assignment = new ExamAssignment();
                assignment.setExam(exam); assignment.setStudentId(studentId);
                exam.getAssignments().add(assignment);
            }
        }
        if (request.batchIds() != null) {
            for (UUID batchId : request.batchIds()) {
                ExamAssignment assignment = new ExamAssignment();
                assignment.setExam(exam); assignment.setBatchId(batchId);
                exam.getAssignments().add(assignment);
            }
        }

        Examination saved = examinations.save(exam);
        if (request.studentIds() != null && !request.studentIds().isEmpty()) {
            notificationClient.notifyExamScheduled(saved.getId(), saved.getTitle(),
                    saved.getStartsAt(), saved.getEndsAt(), saved.getDurationMinutes(), request.studentIds());
        }
        return toExamResponse(saved);
    }

    @Transactional(readOnly=true)
    public ExamDtos.ExamResponse getExam(UUID id) {
        return examinations.findById(id).map(this::toExamResponse)
                .orElseThrow(() -> new IllegalArgumentException("Examination not found"));
    }

    @Transactional(readOnly=true)
    public List<ExamDtos.ExamResponse> listExams() {
        return examinations.findAll().stream().map(this::toExamResponse).toList();
    }

    @Transactional
    public void assignStudent(UUID examId, UUID studentId) {
        Examination exam = findExam(examId);
        if (assignments.findByExamIdAndStudentId(examId, studentId).isPresent()) return;
        ExamAssignment assignment = new ExamAssignment();
        assignment.setExam(exam); assignment.setStudentId(studentId);
        assignments.save(assignment);
        notificationClient.notifyExamScheduled(exam.getId(), exam.getTitle(),
                exam.getStartsAt(), exam.getEndsAt(), exam.getDurationMinutes(), List.of(studentId));
    }

    @Transactional(readOnly=true)
    public List<ExamDtos.AttemptResponse> listMyAttempts(UUID studentId) {
        Instant now = Instant.now();
        return attempts.findByStudentIdOrderByStartedAtDesc(studentId).stream()
                .map(attempt -> toAttemptResponse(attempt, now))
                .toList();
    }

    @Transactional(readOnly=true)
    public List<ExamDtos.AttemptResponse> listExamAttempts(UUID examId) {
        Instant now = Instant.now();
        return attempts.findByExamIdOrderByStartedAtDesc(examId).stream()
                .map(attempt -> toAttemptResponse(attempt, now))
                .toList();
    }

    @Transactional
    public ExamDtos.AttemptResponse startAttempt(UUID examId, UUID studentId) {
        Examination exam = findExam(examId);
        Instant now = Instant.now();
        if (now.isBefore(exam.getStartsAt()) || now.isAfter(exam.getEndsAt())) {
            throw new IllegalArgumentException("Examination is not currently available");
        }

        boolean assignedStudent = exam.getAssignments().stream()
                .anyMatch(assignment -> studentId.equals(assignment.getStudentId()));
        if (!assignedStudent && !exam.getAssignments().isEmpty()) {
            throw new IllegalArgumentException("Student is not assigned to this examination");
        }

        var existing = attempts.findByExamIdAndStudentId(examId, studentId);
        if (existing.isPresent()) {
            ExamAttempt attempt = existing.get();
            if (attempt.getStatus() == AttemptStatus.SUBMITTED || attempt.getStatus() == AttemptStatus.EXPIRED) {
                throw new IllegalStateException("Examination has already been submitted");
            }
            return toAttemptResponse(attempt, now);
        }

        ExamAttempt attempt = new ExamAttempt();
        attempt.setExam(exam);
        attempt.setStudentId(studentId);
        attempt.setStartedAt(now);
        Instant durationDeadline = now.plusSeconds(exam.getDurationMinutes() * 60L);
        attempt.setDeadlineAt(durationDeadline.isBefore(exam.getEndsAt()) ? durationDeadline : exam.getEndsAt());
        attempt.setStatus(AttemptStatus.IN_PROGRESS);
        return toAttemptResponse(attempts.save(attempt), now);
    }

    @Transactional
    public ExamDtos.AttemptResponse submitAttempt(UUID examId, UUID studentId) {
        ExamAttempt attempt = attempts.findByExamIdAndStudentId(examId, studentId)
                .orElseThrow(() -> new IllegalArgumentException("Attempt not found"));
        if (attempt.getStatus() == AttemptStatus.SUBMITTED) {
            throw new IllegalStateException("Examination has already been submitted");
        }
        Instant now = Instant.now();
        attempt.setSubmittedAt(now);
        attempt.setStatus(now.isAfter(attempt.getDeadlineAt()) ? AttemptStatus.EXPIRED : AttemptStatus.SUBMITTED);
        return toAttemptResponse(attempts.save(attempt), now);
    }

    private Examination findExam(UUID examId) {
        return examinations.findById(examId).orElseThrow(() -> new IllegalArgumentException("Examination not found"));
    }

    private ExamDtos.ExamResponse toExamResponse(Examination exam) {
        List<ExamDtos.ExamQuestionResponse> questions = exam.getQuestions().stream()
                .map(question -> new ExamDtos.ExamQuestionResponse(question.getQuestionId(), question.getDisplayOrder(), question.getMarks()))
                .toList();
        return new ExamDtos.ExamResponse(exam.getId(), exam.getTitle(), exam.getDescription(), exam.getSubjectId(),
                exam.getDurationMinutes(), exam.getTotalMarks(), exam.getPassingMarks(), exam.isNegativeMarking(),
                exam.getNegativeMarks(), exam.isRandomizeQuestions(), exam.isRandomizeOptions(), exam.getStartsAt(),
                exam.getEndsAt(), exam.getStatus(), questions);
    }

    private ExamDtos.AttemptResponse toAttemptResponse(ExamAttempt attempt, Instant serverTime) {
        return new ExamDtos.AttemptResponse(attempt.getId(), attempt.getExam().getId(), attempt.getStudentId(),
                attempt.getStatus(), attempt.getStartedAt(), attempt.getDeadlineAt(), attempt.getSubmittedAt(), serverTime);
    }
}
