package com.smartassess.exam.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name="examinations")
public class Examination {
    @Id
    @Column(columnDefinition="CHAR(36)")
    private UUID id;
    @Column(nullable=false, length=200)
    private String title;
    @Column(columnDefinition="TEXT")
    private String description;
    @Column(name="subject_id", nullable=false, columnDefinition="CHAR(36)")
    private UUID subjectId;
    @Column(name="duration_minutes", nullable=false)
    private int durationMinutes;
    @Column(name="total_marks", nullable=false, precision=8, scale=2)
    private BigDecimal totalMarks;
    @Column(name="passing_marks", nullable=false, precision=8, scale=2)
    private BigDecimal passingMarks;
    @Column(name="negative_marking", nullable=false)
    private boolean negativeMarking;
    @Column(name="negative_marks", nullable=false, precision=6, scale=2)
    private BigDecimal negativeMarks = BigDecimal.ZERO;
    @Column(name="randomize_questions", nullable=false)
    private boolean randomizeQuestions;
    @Column(name="randomize_options", nullable=false)
    private boolean randomizeOptions;
    @Column(name="starts_at", nullable=false)
    private Instant startsAt;
    @Column(name="ends_at", nullable=false)
    private Instant endsAt;
    @Enumerated(EnumType.STRING)
    @Column(nullable=false, length=20)
    private ExamStatus status = ExamStatus.DRAFT;
    @Column(name="created_by", nullable=false, columnDefinition="CHAR(36)")
    private UUID createdBy;
    @Column(name="created_at", nullable=false, updatable=false)
    private Instant createdAt;
    @Column(name="updated_at", nullable=false)
    private Instant updatedAt;

    @OneToMany(mappedBy="exam", cascade=CascadeType.ALL, orphanRemoval=true)
    @OrderBy("displayOrder ASC")
    private List<ExamQuestion> questions = new ArrayList<>();

    @OneToMany(mappedBy="exam", cascade=CascadeType.ALL, orphanRemoval=true)
    private List<ExamAssignment> assignments = new ArrayList<>();

    @PrePersist
    void onCreate() { if (id == null) id = UUID.randomUUID(); Instant now=Instant.now(); createdAt=now; updatedAt=now; }
    @PreUpdate
    void onUpdate() { updatedAt=Instant.now(); }

    public UUID getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public UUID getSubjectId() { return subjectId; }
    public void setSubjectId(UUID subjectId) { this.subjectId = subjectId; }
    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
    public BigDecimal getTotalMarks() { return totalMarks; }
    public void setTotalMarks(BigDecimal totalMarks) { this.totalMarks = totalMarks; }
    public BigDecimal getPassingMarks() { return passingMarks; }
    public void setPassingMarks(BigDecimal passingMarks) { this.passingMarks = passingMarks; }
    public boolean isNegativeMarking() { return negativeMarking; }
    public void setNegativeMarking(boolean negativeMarking) { this.negativeMarking = negativeMarking; }
    public BigDecimal getNegativeMarks() { return negativeMarks; }
    public void setNegativeMarks(BigDecimal negativeMarks) { this.negativeMarks = negativeMarks; }
    public boolean isRandomizeQuestions() { return randomizeQuestions; }
    public void setRandomizeQuestions(boolean randomizeQuestions) { this.randomizeQuestions = randomizeQuestions; }
    public boolean isRandomizeOptions() { return randomizeOptions; }
    public void setRandomizeOptions(boolean randomizeOptions) { this.randomizeOptions = randomizeOptions; }
    public Instant getStartsAt() { return startsAt; }
    public void setStartsAt(Instant startsAt) { this.startsAt = startsAt; }
    public Instant getEndsAt() { return endsAt; }
    public void setEndsAt(Instant endsAt) { this.endsAt = endsAt; }
    public ExamStatus getStatus() { return status; }
    public void setStatus(ExamStatus status) { this.status = status; }
    public UUID getCreatedBy() { return createdBy; }
    public void setCreatedBy(UUID createdBy) { this.createdBy = createdBy; }
    public List<ExamQuestion> getQuestions() { return questions; }
    public List<ExamAssignment> getAssignments() { return assignments; }
}
