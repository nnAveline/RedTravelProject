package com.aveline.controller.api;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.aveline.entity.Review;
import com.aveline.repository.ReviewRepository;

@RestController
@RequestMapping("/api/reviews")
public class ReviewApiController {

    private final ReviewRepository reviewRepository;

    public ReviewApiController(ReviewRepository reviewRepository) {
        this.reviewRepository = reviewRepository;
    }

    @GetMapping(value = "/{landmarkId}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<Map<String, Object>>> listByLandmark(@PathVariable String landmarkId) {
        List<Review> reviews = reviewRepository.findByLandmarkIdOrderByCreatedAtDesc(landmarkId);
        List<Map<String, Object>> out = reviews.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("username", r.getUsername());
            m.put("rating", r.getRating());
            m.put("content", r.getContent());
            m.put("createdAt", r.getCreatedAt());
            return m;
        }).collect(Collectors.toList());
        return ResponseEntity.ok(out);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> submit(@RequestBody Map<String, Object> body, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("error", "请先登录"));
        }
        String landmarkId = (String) body.get("landmarkId");
        Integer rating = body.get("rating") instanceof Number n ? n.intValue() : null;
        String content = (String) body.get("content");

        if (landmarkId == null || rating == null || rating < 1 || rating > 5) {
            return ResponseEntity.badRequest().body(Map.of("error", "参数不完整或评分无效(1-5)"));
        }

        if (reviewRepository.existsByLandmarkIdAndUserId(landmarkId, userId)) {
            return ResponseEntity.badRequest().body(Map.of("error", "您已评价过该景点，请勿重复评价"));
        }

        String username = (String) session.getAttribute("username");

        Review review = reviewRepository.save(new Review(userId, username, landmarkId, rating, content));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", review.getId());
        out.put("username", review.getUsername());
        out.put("rating", review.getRating());
        out.put("content", review.getContent());
        out.put("createdAt", review.getCreatedAt());
        return ResponseEntity.ok(out);
    }
}
