package com.aveline.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.aveline.entity.Review;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findByLandmarkIdOrderByCreatedAtDesc(String landmarkId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.landmarkId = :landmarkId")
    Double avgRatingByLandmarkId(@Param("landmarkId") String landmarkId);

    long countByLandmarkId(String landmarkId);

    boolean existsByLandmarkIdAndUserId(String landmarkId, Long userId);

    long count();

    @Query("SELECT r.landmarkId, AVG(r.rating), COUNT(r) FROM Review r GROUP BY r.landmarkId ORDER BY AVG(r.rating) DESC")
    List<Object[]> ratingGroupByLandmark();

    List<Review> findTop20ByOrderByCreatedAtDesc();

    void deleteByLandmarkId(String landmarkId);
}
