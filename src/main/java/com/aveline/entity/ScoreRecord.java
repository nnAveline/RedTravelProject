package com.aveline.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * 积分记录实体类
 * 记录用户每日积分获取情况
 */
@Entity
@Table(name = "score_records", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"user_id", "record_date"})
})
public class ScoreRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "record_date", nullable = false)
    private LocalDate recordDate;

    @Column(name = "daily_score", nullable = false)
    private Integer dailyScore = 0;

    @Column(name = "total_score_at_time", nullable = false)
    private Integer totalScoreAtTime = 0;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public ScoreRecord() {}

    public ScoreRecord(User user, LocalDate recordDate, Integer dailyScore, Integer totalScoreAtTime) {
        this.user = user;
        this.recordDate = recordDate;
        this.dailyScore = dailyScore;
        this.totalScoreAtTime = totalScoreAtTime;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public LocalDate getRecordDate() { return recordDate; }
    public void setRecordDate(LocalDate recordDate) { this.recordDate = recordDate; }

    public Integer getDailyScore() { return dailyScore; }
    public void setDailyScore(Integer dailyScore) { this.dailyScore = dailyScore; }

    public Integer getTotalScoreAtTime() { return totalScoreAtTime; }
    public void setTotalScoreAtTime(Integer totalScoreAtTime) { this.totalScoreAtTime = totalScoreAtTime; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
