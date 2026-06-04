package com.aveline.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.aveline.entity.QuizQuestion;

public interface QuizQuestionRepository extends JpaRepository<QuizQuestion, String> {

    List<QuizQuestion> findByEnabledTrueOrderBySortOrderAscIdAsc();

    Page<QuizQuestion> findAllByOrderBySortOrderAscIdAsc(Pageable pageable);

    Optional<QuizQuestion> findByIdAndEnabledTrue(String id);
}
