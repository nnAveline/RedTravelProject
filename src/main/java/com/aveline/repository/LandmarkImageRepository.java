package com.aveline.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aveline.entity.LandmarkImage;

public interface LandmarkImageRepository extends JpaRepository<LandmarkImage, Long> {

    List<LandmarkImage> findByLandmarkIdOrderBySortOrderAscIdAsc(String landmarkId);

    long countByLandmarkId(String landmarkId);

    Optional<LandmarkImage> findByIdAndLandmarkId(Long id, String landmarkId);
}
