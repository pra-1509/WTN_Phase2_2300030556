package com.smartassess.assessment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="student_answers")
public class StudentAnswer {
    @Id
    @Column(columnDefinition="CHAR(36)")
    private UUID id;
    @Column(name="attempt_id", nullable=false, columnDefinition="CHAR(36)")
    private UUID attemptId;
    @Column(name="exam_id", nullable=false, columnDefinition="CHAR(36)")
    private UUID examId;
    @Column(name="student_id", nullable=false, columnDefinition="CHAR(36)")
    private UUID studentId;
    @Column(name="question_id", nullable=false, columnDefinition="CHAR(36)")
    private UUID questionId;
    @Column(name="selected_option_ids", columnDefinition="TEXT")
    private String selectedOptionIds;
    @Column(name="answer_text", columnDefinition="TEXT")
    private String answerText;
    @Column(name="marked_for_review", nullable=false)
    private boolean markedForReview;
    @Column(name="saved_at", nullable=false, updatable=false)
    private Instant savedAt;
    @Column(name="updated_at", nullable=false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() { if (id == null) id=UUID.randomUUID(); Instant now=Instant.now(); savedAt=now; updatedAt=now; }
    @PreUpdate
    void onUpdate() { updatedAt=Instant.now(); }

    public UUID getId() { return id; }
    public UUID getAttemptId() { return attemptId; }
    public void setAttemptId(UUID attemptId) { this.attemptId=attemptId; }
    public UUID getExamId() { return examId; }
    public void setExamId(UUID examId) { this.examId=examId; }
    public UUID getStudentId() { return studentId; }
    public void setStudentId(UUID studentId) { this.studentId=studentId; }
    public UUID getQuestionId() { return questionId; }
    public void setQuestionId(UUID questionId) { this.questionId=questionId; }
    public String getSelectedOptionIds() { return selectedOptionIds; }
    public void setSelectedOptionIds(String selectedOptionIds) { this.selectedOptionIds=selectedOptionIds; }
    public String getAnswerText() { return answerText; }
    public void setAnswerText(String answerText) { this.answerText=answerText; }
    public boolean isMarkedForReview() { return markedForReview; }
    public void setMarkedForReview(boolean markedForReview) { this.markedForReview=markedForReview; }
}
