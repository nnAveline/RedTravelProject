package com.aveline.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aveline.entity.QuizQuestion;
import com.aveline.mapper.LandmarkViewMapper;
import com.aveline.repository.QuizQuestionRepository;

@Service
@Transactional(readOnly = true)
public class QuizContentService {

    private final QuizQuestionRepository quizQuestionRepository;

    public QuizContentService(QuizQuestionRepository quizQuestionRepository) {
        this.quizQuestionRepository = quizQuestionRepository;
    }

    public List<Map<String, Object>> listEnabledRaw() {
        return quizQuestionRepository.findByEnabledTrueOrderBySortOrderAscIdAsc().stream()
                .map(LandmarkViewMapper::quizToMap)
                .collect(Collectors.toList());
    }

    public Optional<Map<String, Object>> findByIdRaw(String id) {
        return quizQuestionRepository.findById(id).map(LandmarkViewMapper::quizToMap);
    }

    public Page<Map<String, Object>> listAdmin(Pageable pageable) {
        return quizQuestionRepository.findAllByOrderBySortOrderAscIdAsc(pageable)
                .map(LandmarkViewMapper::quizToMap);
    }

    @Transactional
    public Map<String, Object> create(Map<String, Object> body) {
        String id = String.valueOf(body.get("id")).trim();
        if (id.isBlank()) throw new IllegalArgumentException("id 不能为空");
        if (quizQuestionRepository.existsById(id)) throw new IllegalArgumentException("题目 id 已存在");
        QuizQuestion q = new QuizQuestion();
        q.setId(id);
        q.setEnabled(true);
        q.setSortOrder(0);
        LandmarkViewMapper.applyQuizFromMap(q, body);
        return LandmarkViewMapper.quizToMap(quizQuestionRepository.save(q));
    }

    @Transactional
    public Map<String, Object> update(String id, Map<String, Object> body) {
        QuizQuestion q = quizQuestionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("题目不存在"));
        LandmarkViewMapper.applyQuizFromMap(q, body);
        return LandmarkViewMapper.quizToMap(quizQuestionRepository.save(q));
    }

    @Transactional
    public void disable(String id) {
        QuizQuestion q = quizQuestionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("题目不存在"));
        q.setEnabled(false);
        quizQuestionRepository.save(q);
    }

    public long countAll() {
        return quizQuestionRepository.count();
    }
}
