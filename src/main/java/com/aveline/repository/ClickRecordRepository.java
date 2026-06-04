package com.aveline.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.aveline.entity.ClickRecord;

public interface ClickRecordRepository extends JpaRepository<ClickRecord, Long> {

    long countByLandmarkId(String landmarkId);

    @Query("SELECT c.landmarkId, COUNT(c) FROM ClickRecord c GROUP BY c.landmarkId ORDER BY COUNT(c) DESC")
    List<Object[]> countGroupByLandmark();

    @Query("SELECT COUNT(c) FROM ClickRecord c WHERE c.clickedAt >= :since")
    long countSince(@Param("since") LocalDateTime since);
}
