package com.smartassess.result.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="subject_performance")
public class SubjectPerformance {
    @Id
    @Column(columnDefinition="CHAR(36)")
    private UUID id;
    @Column(name="student_id", nullable=false, columnDefinition="CHAR(36)")
    private UUID studentId;
    @Column(name="subject_id", nullable=false, columnDefinition="CHAR(36)")
    private UUID subjectId;
    @Column(name="exam_count", nullable=false)
    private int examCount;
    @Column(name="average_percentage", nullable=false, precision=5, scale=2)
    private BigDecimal averagePercentage=BigDecimal.ZERO;
    @Column(name="highest_percentage", nullable=false, precision=5, scale=2)
    private BigDecimal highestPercentage=BigDecimal.ZERO;
    @Column(name="weak_topic_score", nullable=false, precision=5, scale=2)
    private BigDecimal weakTopicScore=BigDecimal.ZERO;
    @Column(name="updated_at", nullable=false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() { if (id==null) id=UUID.randomUUID(); updatedAt=Instant.now(); }
    @PreUpdate
    void onUpdate() { updatedAt=Instant.now(); }

    public UUID getId() { return id; }
    public UUID getStudentId() { return studentId; }
    public void setStudentId(UUID studentId) { this.studentId=studentId; }
    public UUID getSubjectId() { return subjectId; }
    public void setSubjectId(UUID subjectId) { this.subjectId=subjectId; }
    public int getExamCount() { return examCount; }
    public void setExamCount(int examCount) { this.examCount=examCount; }
    public BigDecimal getAveragePercentage() { return averagePercentage; }
    public void setAveragePercentage(BigDecimal averagePercentage) { this.averagePercentage=averagePercentage; }
    public BigDecimal getHighestPercentage() { return highestPercentage; }
    public void setHighestPercentage(BigDecimal highestPercentage) { this.highestPercentage=highestPercentage; }
    public BigDecimal getWeakTopicScore() { return weakTopicScore; }
    public void setWeakTopicScore(BigDecimal weakTopicScore) { this.weakTopicScore=weakTopicScore; }
}
