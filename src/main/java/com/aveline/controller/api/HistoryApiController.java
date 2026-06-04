package com.aveline.controller.api;

import com.aveline.service.LandmarkService;
import com.aveline.util.LocaleResolver;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 红色历史时间轴 REST API（支持多语言 locale）
 */
@RestController
@RequestMapping("/api/history")
public class HistoryApiController {

    private static final String DEFAULT_LOCALE = "zh";

    private final LandmarkService landmarkService;

    public HistoryApiController(LandmarkService landmarkService) {
        this.landmarkService = landmarkService;
    }

    @GetMapping(value = "/events", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<Map<String, Object>>> events(
            @RequestParam(required = false) String locale) {
        List<Map<String, Object>> list = landmarkService.getHistoryEvents();
        if (list == null) {
            return ResponseEntity.ok(List.of());
        }
        String loc = (locale != null && !locale.isBlank()) ? locale.trim().toLowerCase(Locale.ROOT) : DEFAULT_LOCALE;
        List<Map<String, Object>> out = list.stream()
                .map(item -> (Map<String, Object>) LocaleResolver.resolve(item, loc))
                .toList();
        return ResponseEntity.ok(out);
    }
}
