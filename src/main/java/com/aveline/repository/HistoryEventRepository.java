package com.aveline.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.aveline.entity.HistoryEvent;

public interface HistoryEventRepository extends JpaRepository<HistoryEvent, String> {

    List<HistoryEvent> findByEnabledTrueOrderBySortOrderAscIdAsc();

    Page<HistoryEvent> findAllByOrderBySortOrderAscIdAsc(Pageable pageable);
}
