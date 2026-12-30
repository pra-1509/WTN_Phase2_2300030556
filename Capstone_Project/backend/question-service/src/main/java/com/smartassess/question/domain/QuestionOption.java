package com.smartassess.question.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name="question_options")
public class QuestionOption {
    @Id
    @Column(columnDefinition="CHAR(36)")
    private UUID id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="question_id", nullable=false)
    private Question question;
    @Column(nullable=false, length=10)
    private String label;
    @Column(name="text_value", nullable=false, length=1000)
    private String text;
    @Column(nullable=false)
    private boolean correct;
    @Column(name="display_order", nullable=false)
    private int displayOrder;

    @PrePersist
    void onCreate() { if (id == null) id = UUID.randomUUID(); }

    public UUID getId() { return id; }
    public Question getQuestion() { return question; }
    public void setQuestion(Question question) { this.question = question; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public boolean isCorrect() { return correct; }
    public void setCorrect(boolean correct) { this.correct = correct; }
    public int getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
}
