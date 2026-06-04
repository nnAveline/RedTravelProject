package com.aveline.controller.api;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.aveline.entity.ScoreRecord;
import com.aveline.entity.User;
import com.aveline.repository.ScoreRecordRepository;
import com.aveline.repository.UserRepository;
import com.aveline.service.LandmarkService;
import com.aveline.util.LocaleResolver;

import jakarta.servlet.http.HttpSession;

/**
 * 答题与积分 API（支持多语言 locale）。
 * 规则：未登录不积分；登录每日上限 50 分，答对 +5 分，答错不扣分；可免费查看答案（不积分）。
 */
@RestController
@RequestMapping("/api/quiz")
public class QuizApiController {

    private static final int DAILY_CAP = 50;
    private static final int POINTS_PER_CORRECT = 5;
    private static final String DEFAULT_LOCALE = "zh";

    private final LandmarkService landmarkService;
    private final UserRepository userRepository;
    private final ScoreRecordRepository scoreRecordRepository;

    public QuizApiController(LandmarkService landmarkService, 
                             UserRepository userRepository, 
                             ScoreRecordRepository scoreRecordRepository) {
        this.landmarkService = landmarkService;
        this.userRepository = userRepository;
        this.scoreRecordRepository = scoreRecordRepository;
    }

    @GetMapping(value = "/random", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> random(
            @RequestParam(defaultValue = "5") int count,
            @RequestParam(required = false) String locale) {
        try {
            List<Map<String, Object>> list = landmarkService.getQuizList();
            if (list == null || list.isEmpty()) {
                return ResponseEntity.ok(List.of());
            }
            String loc = (locale != null && !locale.isBlank()) ? locale.trim().toLowerCase(Locale.ROOT) : DEFAULT_LOCALE;
            List<Map<String, Object>> copy = new ArrayList<>(list);
            Collections.shuffle(copy);
            List<Map<String, Object>> out = new ArrayList<>();
            int n = Math.min(Math.max(1, count), copy.size());
            for (int i = 0; i < n; i++) {
                Map<String, Object> item = copy.get(i);
                if (!(item instanceof Map)) continue;
                @SuppressWarnings("unchecked")
                Map<String, Object> resolved = (Map<String, Object>) LocaleResolver.resolve(item, loc);
                out.add(toSafeQuestionMap(resolved));
            }
            return ResponseEntity.ok(out);
        } catch (Exception e) {
            Map<String, Object> err = new HashMap<>();
            err.put("error", "quiz_random_failed");
            err.put("message", e.getMessage());
            return ResponseEntity.status(500).body(err);
        }
    }

    /** 只保留前端需要的字段，避免 Jackson 序列化时因未知类型报错 */
    private Map<String, Object> toSafeQuestionMap(Map<String, Object> q) {
        Map<String, Object> safe = new LinkedHashMap<>();
        putIfPresent(safe, "id", q.get("id"));
        putIfPresent(safe, "type", q.get("type"));
        putIfPresent(safe, "question", q.get("question"));
        putIfPresent(safe, "options", q.get("options"));
        putIfPresent(safe, "category", q.get("category"));
        putIfPresent(safe, "explanation", q.get("explanation"));
        return safe;
    }

    private void putIfPresent(Map<String, Object> target, String key, Object value) {
        if (value != null) target.put(key, value);
    }

    @PostMapping(value = "/submit", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Transactional
    public ResponseEntity<Map<String, Object>> submit(@RequestBody Map<String, Object> body, HttpSession session) {
        String questionId = (String) body.get("questionId");
        String locale = (String) body.get("locale");
        String loc = (locale != null && !locale.isBlank()) ? locale.trim().toLowerCase(Locale.ROOT) : DEFAULT_LOCALE;
        boolean correct = checkAnswer(questionId, body, loc);
        int points = 0;
        int dailyRemaining = DAILY_CAP;

        Object userIdObj = session.getAttribute("userId");
        if (userIdObj != null && correct) {
            Long userId = Long.valueOf(userIdObj.toString());
            Optional<User> userOpt = userRepository.findById(userId);
            if (userOpt.isPresent()) {
                User user = userOpt.get();
                LocalDate today = LocalDate.now();
                ScoreRecord record = scoreRecordRepository.findByUserAndRecordDate(user, today)
                        .orElse(new ScoreRecord(user, today, 0, 0));
                
                int daily = record.getDailyScore();
                if (daily < DAILY_CAP) {
                    int add = Math.min(POINTS_PER_CORRECT, DAILY_CAP - daily);
                    points = add;
                    record.setDailyScore(daily + add);
                    
                    // 更新当前总分快照（可选，方便查询）
                    Integer currentTotal = scoreRecordRepository.getTotalScoreByUser(user);
                    record.setTotalScoreAtTime((currentTotal == null ? 0 : currentTotal) + add);
                    
                    scoreRecordRepository.save(record);
                }
                dailyRemaining = DAILY_CAP - record.getDailyScore();
            }
        }

        Map<String, Object> res = new HashMap<>();
        res.put("correct", correct);
        res.put("points", points);
        res.put("dailyRemaining", dailyRemaining);
        Map<String, Object> question = findQuizById(questionId);
        if (question != null) {
            @SuppressWarnings("unchecked")
            Map<String, Object> resolved = (Map<String, Object>) LocaleResolver.resolve(question, loc);
            if (resolved != null && resolved.containsKey("explanation")) {
                res.put("explanation", resolved.get("explanation"));
            }
        }
        return ResponseEntity.ok(res);
    }

    @PostMapping(value = "/viewAnswer", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> viewAnswer(@RequestBody Map<String, Object> body) {
        String questionId = (String) body.get("questionId");
        String locale = (String) body.get("locale");
        String loc = (locale != null && !locale.isBlank()) ? locale.trim().toLowerCase(Locale.ROOT) : DEFAULT_LOCALE;
        Map<String, Object> question = findQuizById(questionId);
        if (question == null) {
            return ResponseEntity.notFound().build();
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> resolved = (Map<String, Object>) LocaleResolver.resolve(question, loc);
        if (resolved == null) {
            return ResponseEntity.notFound().build();
        }
        Map<String, Object> res = new HashMap<>();
        if (resolved.containsKey("correctIndex")) {
            res.put("correctIndex", resolved.get("correctIndex"));
        }
        if (resolved.containsKey("correctIndices")) {
            res.put("correctIndices", resolved.get("correctIndices"));
        }
        if (resolved.containsKey("correctText")) {
            res.put("correctText", resolved.get("correctText"));
        }
        if (resolved.containsKey("explanation")) {
            res.put("explanation", resolved.get("explanation"));
        }
        return ResponseEntity.ok(res);
    }

    @GetMapping(value = "/score", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> score(HttpSession session) {
        Map<String, Object> res = new HashMap<>();
        Object userIdObj = session.getAttribute("userId");
        if (userIdObj == null) {
            res.put("totalScore", 0);
            res.put("dailyScore", 0);
            res.put("dailyRemaining", DAILY_CAP);
            return ResponseEntity.ok(res);
        }
        
        Long userId = Long.valueOf(userIdObj.toString());
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            LocalDate today = LocalDate.now();
            
            Integer totalScore = scoreRecordRepository.getTotalScoreByUser(user);
            Optional<ScoreRecord> todayRecord = scoreRecordRepository.findByUserAndRecordDate(user, today);
            int daily = todayRecord.map(ScoreRecord::getDailyScore).orElse(0);
            
            res.put("totalScore", totalScore != null ? totalScore : 0);
            res.put("dailyScore", daily);
            res.put("dailyRemaining", DAILY_CAP - daily);
        } else {
            res.put("totalScore", 0);
            res.put("dailyScore", 0);
            res.put("dailyRemaining", DAILY_CAP);
        }
        return ResponseEntity.ok(res);
    }

    private Map<String, Object> findQuizById(String id) {
        List<Map<String, Object>> list = landmarkService.getQuizList();
        if (list == null) return null;
        for (Map<String, Object> q : list) {
            if (id.equals(q.get("id"))) return q;
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private boolean checkAnswer(String questionId, Map<String, Object> body, String locale) {
        Map<String, Object> q = findQuizById(questionId);
        if (q == null) return false;
        Map<String, Object> resolved = (Map<String, Object>) LocaleResolver.resolve(q, locale);
        if (resolved == null) return false;
        String type = (String) resolved.get("type");
        if (type == null) type = (String) q.get("type");
        if ("single".equals(type)) {
            Object idx = body.get("selectedIndex");
            if (idx == null) return false;
            int selected = idx instanceof Number ? ((Number) idx).intValue() : Integer.parseInt(idx.toString());
            Object correct = q.get("correctIndex");
            int c = correct instanceof Number ? ((Number) correct).intValue() : Integer.parseInt(correct.toString());
            return selected == c;
        }
        if ("multiple".equals(type)) {
            Object indices = body.get("selectedIndices");
            if (!(indices instanceof List)) return false;
            List<Integer> selected = new ArrayList<>();
            for (Object o : (List<?>) indices) {
                selected.add(o instanceof Number ? ((Number) o).intValue() : Integer.parseInt(o.toString()));
            }
            Object correctObj = q.get("correctIndices");
            if (!(correctObj instanceof List)) return false;
            List<Integer> correct = new ArrayList<>();
            for (Object o : (List<?>) correctObj) {
                correct.add(o instanceof Number ? ((Number) o).intValue() : Integer.parseInt(o.toString()));
            }
            if (selected.size() != correct.size()) return false;
            Collections.sort(selected);
            Collections.sort(correct);
            return selected.equals(correct);
        }
        if ("fill".equals(type)) {
            String fill = body.get("fillText") != null ? body.get("fillText").toString().trim() : "";
            Object correctObj = resolved.get("correctText");
            if (correctObj == null) correctObj = q.get("correctText");
            String correct = correctObj != null ? correctObj.toString().trim() : "";
            return correct.equalsIgnoreCase(fill);
        }
        return false;
    }
}
