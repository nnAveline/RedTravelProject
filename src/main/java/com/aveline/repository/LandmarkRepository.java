package com.aveline.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.aveline.entity.Landmark;

public interface LandmarkRepository extends JpaRepository<Landmark, String> {

    @EntityGraph(attributePaths = "images")
    List<Landmark> findByEnabledTrueOrderBySortOrderAscIdAsc();

    @EntityGraph(attributePaths = "images")
    Optional<Landmark> findWithImagesById(String id);

    @EntityGraph(attributePaths = "images")
    Optional<Landmark> findWithImagesByIdAndEnabledTrue(String id);

    Page<Landmark> findAllByOrderBySortOrderAscIdAsc(Pageable pageable);

    long countByEnabledTrue();
}
