package com.aveline.controller.api;

import com.aveline.service.LandmarkService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 知识问答 REST API（支持多语言 locale）
 */
@RestController
@RequestMapping("/api/qa")
public class QaApiController {

    private static final String FALLBACK_LOCALE = "zh";

    private final LandmarkService landmarkService;

    public QaApiController(LandmarkService landmarkService) {
        this.landmarkService = landmarkService;
    }

    /** 从 item 中按 locale 取 question/answer 的文本；若为多语言对象则取对应 key，否则当字符串用 */
    @SuppressWarnings("unchecked")
    private static String textForLocale(Object value, String locale) {
        if (value == null) return "";
        if (value instanceof Map) {
            Map<String, Object> map = (Map<String, Object>) value;
            String loc = (locale != null && !locale.isBlank()) ? locale.trim().toLowerCase(Locale.ROOT) : FALLBACK_LOCALE;
            if (map.containsKey(loc)) {
                Object v = map.get(loc);
                return v != null ? v.toString() : "";
            }
            Object fallback = map.get(FALLBACK_LOCALE);
            return fallback != null ? fallback.toString() : "";
        }
        return value.toString();
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<Map<String, Object>>> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String locale) {
        List<Map<String, Object>> list = landmarkService.getQaList();
        if (list == null) {
            return ResponseEntity.ok(List.of());
        }
        String loc = (locale != null && !locale.isBlank()) ? locale.trim().toLowerCase(Locale.ROOT) : FALLBACK_LOCALE;
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> item : list) {
            String question = textForLocale(item.get("question"), loc);
            String answer = textForLocale(item.get("answer"), loc);
            if (q != null && !q.isBlank()) {
                String keyword = q.trim().toLowerCase(Locale.ROOT);
                if (!question.toLowerCase(Locale.ROOT).contains(keyword)
                        && !answer.toLowerCase(Locale.ROOT).contains(keyword)) {
                    continue;
                }
            }
            result.add(Map.<String, Object>of(
                    "id", item.getOrDefault("id", ""),
                    "question", question,
                    "answer", answer));
        }
        return ResponseEntity.ok(result);
    }
}
