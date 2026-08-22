package com.aveline.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.aveline.entity.QaItem;

public interface QaItemRepository extends JpaRepository<QaItem, String> {

    List<QaItem> findByEnabledTrueOrderBySortOrderAscIdAsc();

    Page<QaItem> findAllByOrderBySortOrderAscIdAsc(Pageable pageable);
}
