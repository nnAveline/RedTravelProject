package com.aveline.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "quiz_questions")
public class QuizQuestion {

    @Id
    @Column(length = 64)
    private String id;

    @Column(nullable = false, length = 16)
    private String type;

    @Column(name = "question_json", columnDefinition = "JSON")
    private String questionJson;

    @Column(name = "options_json", columnDefinition = "JSON")
    private String optionsJson;

    @Column(name = "category_json", columnDefinition = "JSON")
    private String categoryJson;

    @Column(name = "explanation_json", columnDefinition = "JSON")
    private String explanationJson;

    @Column(name = "correct_index")
    private Integer correctIndex;

    @Column(name = "correct_indices_json", columnDefinition = "JSON")
    private String correctIndicesJson;

    @Column(name = "correct_text_json", columnDefinition = "JSON")
    private String correctTextJson;

    @Column(name = "sort_order")
    private Integer sortOrder = 0;

    @Column(nullable = false)
    private Boolean enabled = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getQuestionJson() { return questionJson; }
    public void setQuestionJson(String questionJson) { this.questionJson = questionJson; }
    public String getOptionsJson() { return optionsJson; }
    public void setOptionsJson(String optionsJson) { this.optionsJson = optionsJson; }
    public String getCategoryJson() { return categoryJson; }
    public void setCategoryJson(String categoryJson) { this.categoryJson = categoryJson; }
    public String getExplanationJson() { return explanationJson; }
    public void setExplanationJson(String explanationJson) { this.explanationJson = explanationJson; }
    public Integer getCorrectIndex() { return correctIndex; }
    public void setCorrectIndex(Integer correctIndex) { this.correctIndex = correctIndex; }
    public String getCorrectIndicesJson() { return correctIndicesJson; }
    public void setCorrectIndicesJson(String correctIndicesJson) { this.correctIndicesJson = correctIndicesJson; }
    public String getCorrectTextJson() { return correctTextJson; }
    public void setCorrectTextJson(String correctTextJson) { this.correctTextJson = correctTextJson; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public Boolean getEnabled() { return enabled; }
    public void setEnabled(Boolean enabled) { this.enabled = enabled; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
