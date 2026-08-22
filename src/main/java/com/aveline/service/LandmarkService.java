package com.aveline.service;

import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import com.aveline.mapper.LandmarkViewMapper;
import com.aveline.repository.HistoryEventRepository;
import com.aveline.repository.QaItemRepository;
import com.aveline.util.LocaleResolver;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.annotation.PostConstruct;

/**
 * 地标与历史数据服务。
 * 景点、题目、历史事件、问答均从 MySQL 读取；距离矩阵仍从 JSON 加载。
 */
@Service
public class LandmarkService {

    private static final Logger log = LoggerFactory.getLogger(LandmarkService.class);

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final LandmarkContentService landmarkContentService;
    private final QuizContentService quizContentService;
    private final HistoryEventRepository historyEventRepository;
    private final QaItemRepository qaItemRepository;

    private Map<String, Map<String, Object>> distances;

    public LandmarkService(LandmarkContentService landmarkContentService,
                           QuizContentService quizContentService,
                           HistoryEventRepository historyEventRepository,
                           QaItemRepository qaItemRepository) {
        this.landmarkContentService = landmarkContentService;
        this.quizContentService = quizContentService;
        this.historyEventRepository = historyEventRepository;
        this.qaItemRepository = qaItemRepository;
    }

    @PostConstruct
    public void loadStaticJson() {
        distances = loadJsonMapMap("data/distances.json");
        log.info("LandmarkService 静态 JSON 加载完成: 距离={}", size(distances));
    }

    private static int size(List<?> list) { return list == null ? 0 : list.size(); }
    private static int size(Map<?, ?> map) { return map == null ? 0 : map.size(); }

    private InputStream openResourceStream(String path) throws Exception {
        try {
            return new ClassPathResource(path).getInputStream();
        } catch (Exception ignored) {
            ClassLoader cl = Thread.currentThread().getContextClassLoader();
            if (cl != null) {
                InputStream is = cl.getResourceAsStream(path);
                if (is != null) return is;
            }
            InputStream is = LandmarkService.class.getClassLoader().getResourceAsStream(path);
            if (is != null) return is;
            throw new IllegalStateException("classpath 中未找到: " + path);
        }
    }

    private List<Map<String, Object>> loadJsonList(String path) {
        try (InputStream is = openResourceStream(path)) {
            return objectMapper.readValue(is, new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            log.warn("加载 JSON 失败，使用空列表: {} - {}", path, e.getMessage(), e);
            return List.of();
        }
    }

    private Map<String, Map<String, Object>> loadJsonMapMap(String path) {
        try (InputStream is = openResourceStream(path)) {
            return objectMapper.readValue(is, new TypeReference<Map<String, Map<String, Object>>>() {});
        } catch (Exception e) {
            log.warn("加载 JSON 失败，使用空 Map: {} - {}", path, e.getMessage(), e);
            return Map.of();
        }
    }

    public List<Map<String, Object>> getLandmarksList() {
        return landmarkContentService.listEnabledRaw();
    }

    public Map<String, Object> getLandmarkDetail(String id) {
        return landmarkContentService.getDetailRaw(id);
    }

    /** 路线规划等内部调用 */
    public Map<String, Object> getLandmarkDetailAny(String id) {
        return landmarkContentService.getDetailRawAny(id);
    }

    public List<Map<String, Object>> getHistoryEvents() {
        return historyEventRepository.findByEnabledTrueOrderBySortOrderAscIdAsc().stream()
                .map(LandmarkViewMapper::historyEventToMap)
                .collect(Collectors.toList());
    }

    public List<Map<String, Object>> getQaList() {
        return qaItemRepository.findByEnabledTrueOrderBySortOrderAscIdAsc().stream()
                .map(LandmarkViewMapper::qaItemToMap)
                .collect(Collectors.toList());
    }

    public List<Map<String, Object>> getQuizList() {
        return quizContentService.listEnabledRaw();
    }

    public Map<String, Object> getSegmentInfo(String fromId, String toId) {
        if (distances == null) return null;
        String key = fromId + "|" + toId;
        Map<String, Object> seg = distances.get(key);
        if (seg != null) return seg;
        return Map.of("distanceKm", 0, "driveMinutes", 30, "transport", "自驾");
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> getSegmentInfo(String fromId, String toId, String locale) {
        Map<String, Object> raw = getSegmentInfo(fromId, toId);
        if (raw == null) return null;
        String loc = (locale != null && !locale.isBlank()) ? locale.trim().toLowerCase(Locale.ROOT) : "zh";
        return (Map<String, Object>) LocaleResolver.resolve(raw, loc);
    }
}
