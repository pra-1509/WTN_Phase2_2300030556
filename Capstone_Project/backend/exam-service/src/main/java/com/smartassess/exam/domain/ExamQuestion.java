package com.smartassess.exam.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name="exam_questions")
public class ExamQuestion {
    @Id
    @Column(columnDefinition="CHAR(36)")
    private UUID id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="exam_id", nullable=false)
    private Examination exam;
    @Column(name="question_id", nullable=false, columnDefinition="CHAR(36)")
    private UUID questionId;
    @Column(name="display_order", nullable=false)
    private int displayOrder;
    @Column(nullable=false, precision=6, scale=2)
    private BigDecimal marks;

    @PrePersist
    void onCreate() { if (id == null) id = UUID.randomUUID(); }

    public UUID getId() { return id; }
    public Examination getExam() { return exam; }
    public void setExam(Examination exam) { this.exam = exam; }
    public UUID getQuestionId() { return questionId; }
    public void setQuestionId(UUID questionId) { this.questionId = questionId; }
    public int getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
    public BigDecimal getMarks() { return marks; }
    public void setMarks(BigDecimal marks) { this.marks = marks; }
}
