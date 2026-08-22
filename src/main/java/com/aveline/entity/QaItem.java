package com.aveline.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 知识问答条目实体（多语言字段存 JSON）。
 */
@Entity
@Table(name = "qa_items")
public class QaItem {

    @Id
    @Column(length = 64)
    private String id;

    @Column(name = "question_json", columnDefinition = "JSON")
    private String questionJson;

    @Column(name = "answer_json", columnDefinition = "JSON")
    private String answerJson;

    @Column(name = "category_json", columnDefinition = "JSON")
    private String categoryJson;

    @Column(name = "source_fact", columnDefinition = "TEXT")
    private String sourceFact;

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
    public String getQuestionJson() { return questionJson; }
    public void setQuestionJson(String questionJson) { this.questionJson = questionJson; }
    public String getAnswerJson() { return answerJson; }
    public void setAnswerJson(String answerJson) { this.answerJson = answerJson; }
    public String getCategoryJson() { return categoryJson; }
    public void setCategoryJson(String categoryJson) { this.categoryJson = categoryJson; }
    public String getSourceFact() { return sourceFact; }
    public void setSourceFact(String sourceFact) { this.sourceFact = sourceFact; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public Boolean getEnabled() { return enabled; }
    public void setEnabled(Boolean enabled) { this.enabled = enabled; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
