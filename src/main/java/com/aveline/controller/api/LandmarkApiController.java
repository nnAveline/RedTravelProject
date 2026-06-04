package com.aveline.controller.api;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.aveline.entity.ClickRecord;
import com.aveline.repository.ClickRecordRepository;
import com.aveline.repository.ReviewRepository;
import com.aveline.service.LandmarkService;
import com.aveline.util.LocaleResolver;

import jakarta.servlet.http.HttpSession;

/**
 * 地标 REST API（支持多语言 locale）
 */
@RestController
@RequestMapping("/api/landmarks")
public class LandmarkApiController {

    private static final String DEFAULT_LOCALE = "zh";

    private final LandmarkService landmarkService;
    private final ClickRecordRepository clickRecordRepository;
    private final ReviewRepository reviewRepository;

    public LandmarkApiController(LandmarkService landmarkService,
                                  ClickRecordRepository clickRecordRepository,
                                  ReviewRepository reviewRepository) {
        this.landmarkService = landmarkService;
        this.clickRecordRepository = clickRecordRepository;
        this.reviewRepository = reviewRepository;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<Map<String, Object>>> list(
            @RequestParam(required = false) String locale) {
        List<Map<String, Object>> list = landmarkService.getLandmarksList();
        if (list == null) {
            return ResponseEntity.ok(List.of());
        }
        String loc = (locale != null && !locale.isBlank()) ? locale.trim().toLowerCase(Locale.ROOT) : DEFAULT_LOCALE;
        List<Map<String, Object>> out = list.stream()
                .map(item -> (Map<String, Object>) LocaleResolver.resolve(item, loc))
                .toList();
        return ResponseEntity.ok(out);
    }

    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> detail(
            @PathVariable String id,
            @RequestParam(required = false) String locale,
            HttpSession session) {
        Map<String, Object> detail = landmarkService.getLandmarkDetail(id);
        if (detail == null) {
            return ResponseEntity.notFound().build();
        }
        String loc = (locale != null && !locale.isBlank()) ? locale.trim().toLowerCase(Locale.ROOT) : DEFAULT_LOCALE;
        @SuppressWarnings("unchecked")
        Map<String, Object> out = (Map<String, Object>) LocaleResolver.resolve(detail, loc);
        enrichDetailForFrontend(out);

        // 记录点击
        Long userId = (Long) session.getAttribute("userId");
        clickRecordRepository.save(new ClickRecord(userId, id));

        // 附加统计数据
        long clickCount = clickRecordRepository.countByLandmarkId(id);
        Double avgRating = reviewRepository.avgRatingByLandmarkId(id);
        long ratingCount = reviewRepository.countByLandmarkId(id);
        out.put("clickCount", clickCount);
        out.put("avgRating", avgRating != null ? Math.round(avgRating * 10.0) / 10.0 : 0.0);
        out.put("ratingCount", ratingCount);

        return ResponseEntity.ok(out);
    }

    @SuppressWarnings("unchecked")
    private void enrichDetailForFrontend(Map<String, Object> out) {
        Object intro = out.get("简介");
        if (intro == null) intro = out.get("intro");
        if (intro instanceof String s && !s.isBlank()) {
            String[] parts = s.split("\\n\\n");
            List<String> desc = new ArrayList<>();
            for (String p : parts) {
                if (!p.isBlank()) desc.add(p.trim());
            }
            if (desc.isEmpty()) desc.add(s.trim());
            out.put("description", desc);
        }
        if (out.get("openTime") != null && out.get("openingHours") == null) {
            out.put("openingHours", out.get("openTime"));
        }
        if (out.get("value") == null && out.get("valueText") != null) {
            out.put("value", out.get("valueText"));
        }
    }
}
