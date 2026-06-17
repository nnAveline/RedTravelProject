package com.aveline.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.aveline.entity.Landmark;
import com.aveline.entity.LandmarkImage;
import com.aveline.entity.QuizQuestion;
import com.aveline.entity.User;
import com.aveline.entity.UserRole;
import com.aveline.mapper.LandmarkViewMapper;
import com.aveline.repository.LandmarkRepository;
import com.aveline.repository.QuizQuestionRepository;
import com.aveline.repository.UserRepository;
import com.aveline.util.JsonDataHelper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.annotation.PostConstruct;

@Service
public class DataImportExportService {

    private static final Logger log = LoggerFactory.getLogger(DataImportExportService.class);

    private final LandmarkRepository landmarkRepository;
    private final QuizQuestionRepository quizQuestionRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final TransactionTemplate transactionTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${app.data.import-on-startup:true}")
    private boolean importOnStartup;

    @Value("${app.admin.phone:13800138000}")
    private String adminPhone;

    @Value("${app.admin.password:123456}")
    private String adminPassword;

    public DataImportExportService(LandmarkRepository landmarkRepository,
                                   QuizQuestionRepository quizQuestionRepository,
                                   UserRepository userRepository,
                                   UserService userService,
                                   TransactionTemplate transactionTemplate) {
        this.landmarkRepository = landmarkRepository;
        this.quizQuestionRepository = quizQuestionRepository;
        this.userRepository = userRepository;
        this.userService = userService;
        this.transactionTemplate = transactionTemplate;
    }

    @PostConstruct
    public void bootstrap() {
        transactionTemplate.executeWithoutResult(status -> {
            ensureAdminUser();
            if (!importOnStartup) {
                log.info("app.data.import-on-startup=false，跳过 JSON 导入");
                return;
            }
            if (landmarkRepository.count() == 0) {
                log.info("landmarks 表为空，开始从 JSON 导入景点…");
                importLandmarksFromClasspath();
            }
            if (quizQuestionRepository.count() == 0) {
                log.info("quiz_questions 表为空，开始从 JSON 导入题目…");
                importQuizFromClasspath();
            }
        });
    }

    @Transactional
    public void ensureAdminUser() {
        userRepository.findByPhone(adminPhone).ifPresentOrElse(user -> {
            boolean changed = false;
            if (user.getRole() != UserRole.ADMIN) {
                user.setRole(UserRole.ADMIN);
                changed = true;
            }
            if (user.getEmail() == null || !user.getEmail().contains("@")) {
                user.setEmail("admin@xjredtravel.com");
                changed = true;
            }
            if (changed) {
                userRepository.save(user);
            }
        }, () -> {
            User admin = new User();
            admin.setUsername("admin");
            admin.setPhone(adminPhone);
            admin.setEmail("admin@xjredtravel.com");
            admin.setRole(UserRole.ADMIN);
            admin.setPassword(userService.hashPasswordPublic(adminPassword));
            userRepository.save(admin);
            log.info("已创建管理员账号 phone={}", adminPhone);
        });
    }

    @Transactional
    public Map<String, Object> importLandmarksFromClasspath() {
        List<Map<String, Object>> list = loadJsonList("data/landmarks-list.json");
        Map<String, Map<String, Object>> detailMap = loadJsonMapMap("data/landmarks-detail.json");
        Map<String, Map<String, Object>> merged = new LinkedHashMap<>();
        for (Map<String, Object> item : list) {
            String id = String.valueOf(item.get("id"));
            Map<String, Object> m = new LinkedHashMap<>(item);
            if (detailMap.containsKey(id)) {
                m.putAll(detailMap.get(id));
            }
            merged.put(id, m);
        }
        for (Map.Entry<String, Map<String, Object>> e : detailMap.entrySet()) {
            merged.putIfAbsent(e.getKey(), e.getValue());
        }
        int order = 0;
        int count = 0;
        for (Map.Entry<String, Map<String, Object>> e : merged.entrySet()) {
            if (landmarkRepository.existsById(e.getKey())) continue;
            Landmark lm = mapToLandmark(e.getKey(), e.getValue(), order++);
            landmarkRepository.save(lm);
            scanLegacyImages(lm);
            count++;
        }
        log.info("导入景点 {} 条", count);
        return Map.of("imported", count, "total", landmarkRepository.count());
    }

    @Transactional
    public Map<String, Object> importQuizFromClasspath() {
        List<Map<String, Object>> list = loadJsonList("data/quiz.json");
        int order = 0;
        int count = 0;
        for (Map<String, Object> item : list) {
            String id = String.valueOf(item.get("id"));
            if (quizQuestionRepository.existsById(id)) continue;
            QuizQuestion q = mapToQuiz(item, order++);
            quizQuestionRepository.save(q);
            count++;
        }
        log.info("导入题目 {} 条", count);
        return Map.of("imported", count, "total", quizQuestionRepository.count());
    }

    private void scanLegacyImages(Landmark lm) {
        String folder = lm.getFolder();
        if (folder == null || folder.isBlank()) return;
        Path imagesDir = Path.of(System.getProperty("user.dir"), "frontend", "public", "images", folder);
        if (!Files.isDirectory(imagesDir)) return;
        try (Stream<Path> files = Files.list(imagesDir)) {
            List<Path> sorted = files
                    .filter(Files::isRegularFile)
                    .sorted(Comparator.comparing(Path::getFileName))
                    .toList();
            int idx = 0;
            for (Path file : sorted) {
                String name = file.getFileName().toString().toLowerCase();
                if (!name.endsWith(".png") && !name.endsWith(".jpg") && !name.endsWith(".jpeg") && !name.endsWith(".webp")) {
                    continue;
                }
                String url = "/travel/images/" + folder + "/" + file.getFileName();
                LandmarkImage img = new LandmarkImage();
                img.setLandmark(lm);
                img.setUrl(url);
                img.setStoragePath(null);
                img.setSortOrder(idx);
                img.setCover(idx == 0);
                lm.getImages().add(img);
                idx++;
            }
            if (idx > 0) {
                landmarkRepository.save(lm);
            }
        } catch (IOException e) {
            log.warn("扫描 legacy 图片失败: {}", folder, e);
        }
    }

    private Landmark mapToLandmark(String id, Map<String, Object> raw, int sortOrder) {
        Landmark lm = new Landmark();
        lm.setId(id);
        lm.setSortOrder(sortOrder);
        lm.setEnabled(true);
        lm.setVisitDurationMinutes(60);
        lm.setFolder(str(raw.get("folder")));
        lm.setCategory(str(raw.get("category")));
        lm.setAddress(str(raw.get("address")));
        lm.setPhone(str(raw.get("phone")));
        lm.setOpenTime(str(raw.get("openTime")));
        lm.setCoordinates(str(raw.get("coordinates")));
        if (raw.get("visitDurationMinutes") instanceof Number n) {
            lm.setVisitDurationMinutes(n.intValue());
        }
        lm.setTitleJson(JsonDataHelper.toJson(raw.get("title")));
        lm.setLocationJson(JsonDataHelper.toJson(raw.get("location")));
        lm.setTypeJson(JsonDataHelper.toJson(raw.get("type")));
        lm.setLevelJson(JsonDataHelper.toJson(raw.get("level")));
        lm.setTagsJson(JsonDataHelper.toJson(raw.get("tags")));
        Object intro = raw.get("简介");
        if (intro == null) intro = raw.get("intro");
        lm.setIntroJson(JsonDataHelper.toJson(intro));
        return lm;
    }

    private QuizQuestion mapToQuiz(Map<String, Object> raw, int sortOrder) {
        QuizQuestion q = new QuizQuestion();
        q.setId(String.valueOf(raw.get("id")));
        q.setType(String.valueOf(raw.get("type")));
        q.setSortOrder(sortOrder);
        q.setEnabled(true);
        q.setQuestionJson(JsonDataHelper.toJson(raw.get("question")));
        q.setOptionsJson(JsonDataHelper.toJson(raw.get("options")));
        q.setCategoryJson(JsonDataHelper.toJson(raw.get("category")));
        q.setExplanationJson(JsonDataHelper.toJson(raw.get("explanation")));
        if (raw.get("correctIndex") instanceof Number n) q.setCorrectIndex(n.intValue());
        if (raw.get("correctIndices") != null) {
            q.setCorrectIndicesJson(JsonDataHelper.toJson(raw.get("correctIndices")));
        }
        if (raw.get("correctText") != null) {
            q.setCorrectTextJson(JsonDataHelper.toJson(raw.get("correctText")));
        }
        return q;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> exportLandmarksListFormat() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Landmark lm : landmarkRepository.findAll()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", lm.getId());
            item.put("folder", lm.getFolder());
            item.put("category", lm.getCategory());
            item.put("title", JsonDataHelper.parseMap(lm.getTitleJson()));
            item.put("location", JsonDataHelper.parseMap(lm.getLocationJson()));
            item.put("type", JsonDataHelper.parseMap(lm.getTypeJson()));
            item.put("level", JsonDataHelper.parseMap(lm.getLevelJson()));
            item.put("tags", JsonDataHelper.parseMap(lm.getTagsJson()));
            item.put("简介", JsonDataHelper.parseMap(lm.getIntroJson()));
            out.add(item);
        }
        return out;
    }

    @Transactional(readOnly = true)
    public Map<String, Map<String, Object>> exportLandmarksDetailFormat() {
        Map<String, Map<String, Object>> out = new LinkedHashMap<>();
        for (Landmark lm : landmarkRepository.findAll()) {
            landmarkRepository.findWithImagesById(lm.getId()).ifPresent(full -> {
                out.put(full.getId(), LandmarkViewMapper.toDetailMap(full));
            });
        }
        return out;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> exportQuiz() {
        return quizQuestionRepository.findAll().stream()
                .map(LandmarkViewMapper::quizToMap)
                .toList();
    }

    private List<Map<String, Object>> loadJsonList(String path) {
        try (InputStream is = openResourceStream(path)) {
            if (is == null) {
                log.warn("JSON 文件不存在，跳过加载: {}", path);
                return List.of();
            }
            return objectMapper.readValue(is, new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            log.warn("加载 JSON 失败，使用空列表: {} - {}", path, e.getMessage());
            return List.of();
        }
    }

    private Map<String, Map<String, Object>> loadJsonMapMap(String path) {
        try (InputStream is = openResourceStream(path)) {
            if (is == null) {
                log.warn("JSON 文件不存在，跳过加载: {}", path);
                return Map.of();
            }
            return objectMapper.readValue(is, new TypeReference<Map<String, Map<String, Object>>>() {});
        } catch (Exception e) {
            log.warn("加载 JSON 失败，使用空 Map: {} - {}", path, e.getMessage());
            return Map.of();
        }
    }

    private InputStream openResourceStream(String path) {
        try {
            return new ClassPathResource(path).getInputStream();
        } catch (Exception ignored) {
            return getClass().getClassLoader().getResourceAsStream(path);
        }
    }

    private static String str(Object v) {
        return v == null ? null : v.toString();
    }
}
