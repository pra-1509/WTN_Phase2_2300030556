package com.smartassess.assessment.domain;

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
@Table(name="programming_submissions")
public class ProgrammingSubmission {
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
    @Column(nullable=false, length=20)
    private String language;
    @Column(name="source_code", nullable=false, columnDefinition="TEXT")
    private String sourceCode;
    @Enumerated(EnumType.STRING)
    @Column(nullable=false, length=20)
    private SubmissionStatus status=SubmissionStatus.QUEUED;
    @Column(name="passed_test_cases", nullable=false)
    private int passedTestCases;
    @Column(name="total_test_cases", nullable=false)
    private int totalTestCases;
    @Column(nullable=false, precision=8, scale=2)
    private BigDecimal score=BigDecimal.ZERO;
    @Column(name="compile_output", columnDefinition="TEXT")
    private String compileOutput;
    @Column(name="submitted_at", nullable=false, updatable=false)
    private Instant submittedAt;

    @PrePersist
    void onCreate() { if (id==null) id=UUID.randomUUID(); submittedAt=Instant.now(); }

    public UUID getId() { return id; }
    public UUID getAttemptId() { return attemptId; }
    public void setAttemptId(UUID attemptId) { this.attemptId=attemptId; }
    public UUID getExamId() { return examId; }
    public void setExamId(UUID examId) { this.examId=examId; }
    public UUID getStudentId() { return studentId; }
    public void setStudentId(UUID studentId) { this.studentId=studentId; }
    public UUID getQuestionId() { return questionId; }
    public void setQuestionId(UUID questionId) { this.questionId=questionId; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language=language.toUpperCase(); }
    public String getSourceCode() { return sourceCode; }
    public void setSourceCode(String sourceCode) { this.sourceCode=sourceCode; }
    public SubmissionStatus getStatus() { return status; }
    public void setStatus(SubmissionStatus status) { this.status=status; }
    public int getPassedTestCases() { return passedTestCases; }
    public void setPassedTestCases(int passedTestCases) { this.passedTestCases=passedTestCases; }
    public int getTotalTestCases() { return totalTestCases; }
    public void setTotalTestCases(int totalTestCases) { this.totalTestCases=totalTestCases; }
    public BigDecimal getScore() { return score; }
    public void setScore(BigDecimal score) { this.score=score; }
    public String getCompileOutput() { return compileOutput; }
    public void setCompileOutput(String compileOutput) { this.compileOutput=compileOutput; }
}
