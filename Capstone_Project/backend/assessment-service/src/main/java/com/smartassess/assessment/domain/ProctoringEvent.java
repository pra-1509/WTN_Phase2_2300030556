package com.smartassess.assessment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="proctoring_events")
public class ProctoringEvent {
    @Id
    @Column(columnDefinition="CHAR(36)")
    private UUID id;
    @Column(name="attempt_id", nullable=false, columnDefinition="CHAR(36)")
    private UUID attemptId;
    @Column(name="exam_id", nullable=false, columnDefinition="CHAR(36)")
    private UUID examId;
    @Column(name="student_id", nullable=false, columnDefinition="CHAR(36)")
    private UUID studentId;
    @Column(name="event_type", nullable=false, length=40)
    private String eventType;
    @Enumerated(EnumType.STRING)
    @Column(nullable=false, length=20)
    private ProctorSeverity severity;
    @Column(columnDefinition="TEXT")
    private String details;
    @Enumerated(EnumType.STRING)
    @Column(name="review_status", nullable=false, length=20)
    private ReviewStatus reviewStatus=ReviewStatus.PENDING_REVIEW;
    @Column(name="occurred_at", nullable=false)
    private Instant occurredAt;
    @Column(name="recorded_at", nullable=false, updatable=false)
    private Instant recordedAt;

    @PrePersist
    void onCreate() { if (id==null) id=UUID.randomUUID(); recordedAt=Instant.now(); if (occurredAt==null) occurredAt=Instant.now(); }

    public UUID getId() { return id; }
    public UUID getAttemptId() { return attemptId; }
    public void setAttemptId(UUID attemptId) { this.attemptId=attemptId; }
    public UUID getExamId() { return examId; }
    public void setExamId(UUID examId) { this.examId=examId; }
    public UUID getStudentId() { return studentId; }
    public void setStudentId(UUID studentId) { this.studentId=studentId; }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType=eventType; }
    public ProctorSeverity getSeverity() { return severity; }
    public void setSeverity(ProctorSeverity severity) { this.severity=severity; }
    public String getDetails() { return details; }
    public void setDetails(String details) { this.details=details; }
    public ReviewStatus getReviewStatus() { return reviewStatus; }
    public void setReviewStatus(ReviewStatus reviewStatus) { this.reviewStatus=reviewStatus; }
    public Instant getOccurredAt() { return occurredAt; }
    public void setOccurredAt(Instant occurredAt) { this.occurredAt=occurredAt; }
}
