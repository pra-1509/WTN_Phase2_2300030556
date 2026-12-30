package com.smartassess.exam.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="exam_attempts")
public class ExamAttempt {
    @Id
    @Column(columnDefinition="CHAR(36)")
    private UUID id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="exam_id", nullable=false)
    private Examination exam;
    @Column(name="student_id", nullable=false, columnDefinition="CHAR(36)")
    private UUID studentId;
    @Column(name="started_at", nullable=false)
    private Instant startedAt;
    @Column(name="deadline_at", nullable=false)
    private Instant deadlineAt;
    @Column(name="submitted_at")
    private Instant submittedAt;
    @Enumerated(EnumType.STRING)
    @Column(nullable=false, length=20)
    private AttemptStatus status = AttemptStatus.IN_PROGRESS;

    @PrePersist
    void onCreate() { if (id == null) id = UUID.randomUUID(); }

    public UUID getId() { return id; }
    public Examination getExam() { return exam; }
    public void setExam(Examination exam) { this.exam = exam; }
    public UUID getStudentId() { return studentId; }
    public void setStudentId(UUID studentId) { this.studentId = studentId; }
    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
    public Instant getDeadlineAt() { return deadlineAt; }
    public void setDeadlineAt(Instant deadlineAt) { this.deadlineAt = deadlineAt; }
    public Instant getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
    public AttemptStatus getStatus() { return status; }
    public void setStatus(AttemptStatus status) { this.status = status; }
}
