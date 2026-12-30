package com.smartassess.exam.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="exam_assignments")
public class ExamAssignment {
    @Id
    @Column(columnDefinition="CHAR(36)")
    private UUID id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="exam_id", nullable=false)
    private Examination exam;
    @Column(name="student_id", columnDefinition="CHAR(36)")
    private UUID studentId;
    @Column(name="batch_id", columnDefinition="CHAR(36)")
    private UUID batchId;
    @Column(name="created_at", nullable=false, updatable=false)
    private Instant createdAt;

    @PrePersist
    void onCreate() { if (id == null) id = UUID.randomUUID(); createdAt=Instant.now(); }

    public UUID getId() { return id; }
    public Examination getExam() { return exam; }
    public void setExam(Examination exam) { this.exam = exam; }
    public UUID getStudentId() { return studentId; }
    public void setStudentId(UUID studentId) { this.studentId = studentId; }
    public UUID getBatchId() { return batchId; }
    public void setBatchId(UUID batchId) { this.batchId = batchId; }
}
