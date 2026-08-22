package com.aveline.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aveline.entity.HistoryEvent;
import com.aveline.mapper.LandmarkViewMapper;
import com.aveline.repository.HistoryEventRepository;

@Service
@Transactional(readOnly = true)
public class HistoryContentService {

    private final HistoryEventRepository historyEventRepository;

    public HistoryContentService(HistoryEventRepository historyEventRepository) {
        this.historyEventRepository = historyEventRepository;
    }

    public List<Map<String, Object>> listEnabledRaw() {
        return historyEventRepository.findByEnabledTrueOrderBySortOrderAscIdAsc().stream()
                .map(LandmarkViewMapper::historyEventToMap)
                .collect(Collectors.toList());
    }

    public Page<Map<String, Object>> listAdmin(Pageable pageable) {
        return historyEventRepository.findAllByOrderBySortOrderAscIdAsc(pageable)
                .map(LandmarkViewMapper::historyEventToMap);
    }

    public Optional<Map<String, Object>> findByIdRaw(String id) {
        return historyEventRepository.findById(id).map(LandmarkViewMapper::historyEventToMap);
    }

    @Transactional
    public Map<String, Object> create(Map<String, Object> body) {
        String id = String.valueOf(body.get("id")).trim();
        if (id.isBlank()) throw new IllegalArgumentException("id 不能为空");
        if (historyEventRepository.existsById(id)) throw new IllegalArgumentException("历史事件 id 已存在");
        HistoryEvent e = new HistoryEvent();
        e.setId(id);
        e.setEnabled(true);
        e.setSortOrder(0);
        LandmarkViewMapper.applyHistoryFromMap(e, body);
        return LandmarkViewMapper.historyEventToMap(historyEventRepository.save(e));
    }

    @Transactional
    public Map<String, Object> update(String id, Map<String, Object> body) {
        HistoryEvent e = historyEventRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("历史事件不存在"));
        LandmarkViewMapper.applyHistoryFromMap(e, body);
        return LandmarkViewMapper.historyEventToMap(historyEventRepository.save(e));
    }

    @Transactional
    public void disable(String id) {
        HistoryEvent e = historyEventRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("历史事件不存在"));
        e.setEnabled(false);
        historyEventRepository.save(e);
    }
}
