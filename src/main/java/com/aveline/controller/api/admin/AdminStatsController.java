package com.aveline.controller.api.admin;

import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.DeleteMapping;

import com.aveline.repository.ReviewRepository;
import com.aveline.service.StatsService;

@RestController
@RequestMapping("/api/admin")
public class AdminStatsController {

    private final StatsService statsService;
    private final ReviewRepository reviewRepository;

    public AdminStatsController(StatsService statsService,
                                ReviewRepository reviewRepository) {
        this.statsService = statsService;
        this.reviewRepository = reviewRepository;
    }

    @GetMapping(value = "/stats", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> stats() {
        return ResponseEntity.ok(statsService.getSummary());
    }

    @DeleteMapping("/reviews/{id}")
    public ResponseEntity<Map<String, Object>> deleteReview(@PathVariable Long id) {
        if (reviewRepository.existsById(id)) {
            reviewRepository.deleteById(id);
            return ResponseEntity.ok(Map.of("ok", true));
        }
        return ResponseEntity.notFound().build();
    }
}
