package com.aveline.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.aveline.repository.ClickRecordRepository;
import com.aveline.repository.ReviewRepository;

@Service
public class StatsService {

    private final ClickRecordRepository clickRecordRepository;
    private final ReviewRepository reviewRepository;

    public StatsService(ClickRecordRepository clickRecordRepository,
                        ReviewRepository reviewRepository) {
        this.clickRecordRepository = clickRecordRepository;
        this.reviewRepository = reviewRepository;
    }

    public Map<String, Object> getSummary() {
        Map<String, Object> summary = new LinkedHashMap<>();

        List<Object[]> clickRank = clickRecordRepository.countGroupByLandmark();
        List<Object[]> ratingRank = reviewRepository.ratingGroupByLandmark();

        long totalClicks = clickRank.stream().mapToLong(arr -> (Long) arr[1]).sum();
        long totalReviews = reviewRepository.count();
        Double overallAvg = ratingRank.stream()
                .mapToDouble(arr -> (Double) arr[1])
                .average()
                .orElse(0.0);

        summary.put("totalClicks", totalClicks);
        summary.put("totalReviews", totalReviews);
        summary.put("overallAvgRating", Math.round(overallAvg * 10.0) / 10.0);

        summary.put("clickRank", clickRank.stream().map(arr -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("landmarkId", arr[0]);
            m.put("count", arr[1]);
            return m;
        }).collect(Collectors.toList()));

        summary.put("ratingRank", ratingRank.stream().map(arr -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("landmarkId", arr[0]);
            m.put("avgRating", Math.round((Double) arr[1] * 10.0) / 10.0);
            m.put("reviewCount", arr[2]);
            return m;
        }).collect(Collectors.toList()));

        // 最近20条评价
        summary.put("recentReviews", reviewRepository.findTop20ByOrderByCreatedAtDesc().stream()
            .map(r -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", r.getId());
                m.put("username", r.getUsername());
                m.put("landmarkId", r.getLandmarkId());
                m.put("rating", r.getRating());
                m.put("content", r.getContent());
                m.put("createdAt", r.getCreatedAt());
                return m;
            }).collect(Collectors.toList()));

        return summary;
    }
}
