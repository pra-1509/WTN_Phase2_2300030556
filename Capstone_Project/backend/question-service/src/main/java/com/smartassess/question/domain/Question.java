package com.smartassess.question.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "questions")
public class Question {
    @Id
    @Column(columnDefinition = "CHAR(36)")
    private UUID id;

    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="subject_id", nullable=false)
    private Subject subject;

    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="category_id")
    private QuestionCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable=false, length=20)
    private QuestionType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable=false, length=10)
    private Difficulty difficulty;

    @Column(nullable=false, columnDefinition="TEXT")
    private String prompt;

    @Column(columnDefinition="TEXT")
    private String explanation;

    @Column(nullable=false, precision=6, scale=2)
    private BigDecimal marks = BigDecimal.ONE;

    @Column(name="negative_marks", nullable=false, precision=6, scale=2)
    private BigDecimal negativeMarks = BigDecimal.ZERO;

    @Column(nullable=false)
    private boolean published;

    @Column(name="created_by", nullable=false, columnDefinition="CHAR(36)")
    private UUID createdBy;

    @Column(name="created_at", nullable=false, updatable=false)
    private Instant createdAt;

    @Column(name="updated_at", nullable=false)
    private Instant updatedAt;

    @OneToMany(mappedBy="question", cascade=CascadeType.ALL, orphanRemoval=true)
    @OrderBy("displayOrder ASC")
    private List<QuestionOption> options = new ArrayList<>();

    @OneToMany(mappedBy="question", cascade=CascadeType.ALL, orphanRemoval=true)
    @OrderBy("displayOrder ASC")
    private List<TestCase> testCases = new ArrayList<>();

    @ElementCollection(fetch=FetchType.EAGER)
    @CollectionTable(name="question_tags", joinColumns=@JoinColumn(name="question_id"))
    @Column(name="tag", length=50)
    private Set<String> tags = new HashSet<>();

    @PrePersist
    void onCreate() {
        if (id == null) id = UUID.randomUUID();
        Instant now = Instant.now(); createdAt = now; updatedAt = now;
    }

    @PreUpdate
    void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public Subject getSubject() { return subject; }
    public void setSubject(Subject subject) { this.subject = subject; }
    public QuestionCategory getCategory() { return category; }
    public void setCategory(QuestionCategory category) { this.category = category; }
    public QuestionType getType() { return type; }
    public void setType(QuestionType type) { this.type = type; }
    public Difficulty getDifficulty() { return difficulty; }
    public void setDifficulty(Difficulty difficulty) { this.difficulty = difficulty; }
    public String getPrompt() { return prompt; }
    public void setPrompt(String prompt) { this.prompt = prompt; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
    public BigDecimal getMarks() { return marks; }
    public void setMarks(BigDecimal marks) { this.marks = marks; }
    public BigDecimal getNegativeMarks() { return negativeMarks; }
    public void setNegativeMarks(BigDecimal negativeMarks) { this.negativeMarks = negativeMarks; }
    public boolean isPublished() { return published; }
    public void setPublished(boolean published) { this.published = published; }
    public UUID getCreatedBy() { return createdBy; }
    public void setCreatedBy(UUID createdBy) { this.createdBy = createdBy; }
    public List<QuestionOption> getOptions() { return options; }
    public List<TestCase> getTestCases() { return testCases; }
    public Set<String> getTags() { return tags; }
}
