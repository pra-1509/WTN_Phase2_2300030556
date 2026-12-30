package com.smartassess.result.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="exam_results")
public class ExamResult {
    @Id
    @Column(columnDefinition="CHAR(36)")
    private UUID id;
    @Column(name="exam_id", nullable=false, columnDefinition="CHAR(36)")
    private UUID examId;
    @Column(name="attempt_id", nullable=false, columnDefinition="CHAR(36)")
    private UUID attemptId;
    @Column(name="student_id", nullable=false, columnDefinition="CHAR(36)")
    private UUID studentId;
    @Column(name="subject_id", nullable=false, columnDefinition="CHAR(36)")
    private UUID subjectId;
    @Column(name="total_marks", nullable=false, precision=8, scale=2)
    private BigDecimal totalMarks;
    @Column(name="obtained_marks", nullable=false, precision=8, scale=2)
    private BigDecimal obtainedMarks;
    @Column(nullable=false, precision=5, scale=2)
    private BigDecimal percentage;
    @Column(name="passing_marks", nullable=false, precision=8, scale=2)
    private BigDecimal passingMarks;
    @Enumerated(EnumType.STRING)
    @Column(nullable=false, length=10)
    private ResultStatus status;
    @Column(name="rank_position")
    private Integer rankPosition;
    @Column(nullable=false)
    private boolean published;
    @Column(name="generated_at", nullable=false, updatable=false)
    private Instant generatedAt;
    @Column(name="published_at")
    private Instant publishedAt;

    @PrePersist
    void onCreate() { if (id == null) id=UUID.randomUUID(); generatedAt=Instant.now(); }

    public UUID getId() { return id; }
    public UUID getExamId() { return examId; }
    public void setExamId(UUID examId) { this.examId=examId; }
    public UUID getAttemptId() { return attemptId; }
    public void setAttemptId(UUID attemptId) { this.attemptId=attemptId; }
    public UUID getStudentId() { return studentId; }
    public void setStudentId(UUID studentId) { this.studentId=studentId; }
    public UUID getSubjectId() { return subjectId; }
    public void setSubjectId(UUID subjectId) { this.subjectId=subjectId; }
    public BigDecimal getTotalMarks() { return totalMarks; }
    public void setTotalMarks(BigDecimal totalMarks) { this.totalMarks=totalMarks; }
    public BigDecimal getObtainedMarks() { return obtainedMarks; }
    public void setObtainedMarks(BigDecimal obtainedMarks) { this.obtainedMarks=obtainedMarks; }
    public BigDecimal getPercentage() { return percentage; }
    public void setPercentage(BigDecimal percentage) { this.percentage=percentage; }
    public BigDecimal getPassingMarks() { return passingMarks; }
    public void setPassingMarks(BigDecimal passingMarks) { this.passingMarks=passingMarks; }
    public ResultStatus getStatus() { return status; }
    public void setStatus(ResultStatus status) { this.status=status; }
    public Integer getRankPosition() { return rankPosition; }
    public void setRankPosition(Integer rankPosition) { this.rankPosition=rankPosition; }
    public boolean isPublished() { return published; }
    public void setPublished(boolean published) { this.published=published; if (published && publishedAt == null) publishedAt=Instant.now(); }
    public Instant getGeneratedAt() { return generatedAt; }
}
