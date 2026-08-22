package com.aveline.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aveline.entity.QaItem;
import com.aveline.mapper.LandmarkViewMapper;
import com.aveline.repository.QaItemRepository;

@Service
@Transactional(readOnly = true)
public class QaContentService {

    private final QaItemRepository qaItemRepository;

    public QaContentService(QaItemRepository qaItemRepository) {
        this.qaItemRepository = qaItemRepository;
    }

    public List<Map<String, Object>> listEnabledRaw() {
        return qaItemRepository.findByEnabledTrueOrderBySortOrderAscIdAsc().stream()
                .map(LandmarkViewMapper::qaItemToMap)
                .collect(Collectors.toList());
    }

    public Page<Map<String, Object>> listAdmin(Pageable pageable) {
        return qaItemRepository.findAllByOrderBySortOrderAscIdAsc(pageable)
                .map(LandmarkViewMapper::qaItemToMap);
    }

    public Optional<Map<String, Object>> findByIdRaw(String id) {
        return qaItemRepository.findById(id).map(LandmarkViewMapper::qaItemToMap);
    }

    @Transactional
    public Map<String, Object> create(Map<String, Object> body) {
        String id = String.valueOf(body.get("id")).trim();
        if (id.isBlank()) throw new IllegalArgumentException("id 不能为空");
        if (qaItemRepository.existsById(id)) throw new IllegalArgumentException("问答 id 已存在");
        QaItem q = new QaItem();
        q.setId(id);
        q.setEnabled(true);
        q.setSortOrder(0);
        LandmarkViewMapper.applyQaFromMap(q, body);
        return LandmarkViewMapper.qaItemToMap(qaItemRepository.save(q));
    }

    @Transactional
    public Map<String, Object> update(String id, Map<String, Object> body) {
        QaItem q = qaItemRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("问答不存在"));
        LandmarkViewMapper.applyQaFromMap(q, body);
        return LandmarkViewMapper.qaItemToMap(qaItemRepository.save(q));
    }

    @Transactional
    public void disable(String id) {
        QaItem q = qaItemRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("问答不存在"));
        q.setEnabled(false);
        qaItemRepository.save(q);
    }
}
