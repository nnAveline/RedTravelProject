package com.aveline.repository;

import com.aveline.entity.ScoreRecord;
import com.aveline.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface ScoreRecordRepository extends JpaRepository<ScoreRecord, Long> {
    
    /**
     * 根据用户和日期查找积分记录
     */
    Optional<ScoreRecord> findByUserAndRecordDate(User user, LocalDate recordDate);

    /**
     * 获取用户所有历史积分的总和
     */
    @Query("SELECT SUM(sr.dailyScore) FROM ScoreRecord sr WHERE sr.user = :user")
    Integer getTotalScoreByUser(@Param("user") User user);
}
