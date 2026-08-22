package com.aveline.controller.api.admin;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.aveline.entity.SystemConfig;
import com.aveline.repository.SystemConfigRepository;
import com.aveline.util.JsonDataHelper;

@RestController
@RequestMapping("/api/admin/config")
public class AdminConfigController {

    private static final String KEY_PROJECT_NAME = "project_name";

    private final SystemConfigRepository configRepository;

    public AdminConfigController(SystemConfigRepository configRepository) {
        this.configRepository = configRepository;
    }

    /** 项目名称（多语言 zh/en/ug/ru）；旧数据为纯字符串时视为 zh。 */
    @GetMapping(value = "/project-name", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> getProjectName() {
        String value = configRepository.findById(KEY_PROJECT_NAME)
                .map(SystemConfig::getConfigValue)
                .orElse("");
        Map<String, Object> name = new LinkedHashMap<>();
        if (value != null && value.trim().startsWith("{")) {
            name = JsonDataHelper.parseMap(value);
        } else if (value != null && !value.isBlank()) {
            name.put("zh", value);
        }
        return ResponseEntity.ok(Map.of("projectName", name));
    }

    @PutMapping(value = "/project-name", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> updateProjectName(@RequestBody Map<String, Object> body) {
        Object nameObj = body.get("projectName");
        String json = JsonDataHelper.toJson(nameObj);
        if (json == null || json.isBlank() || "{}".equals(json) || "null".equals(json)) {
            return ResponseEntity.badRequest().body(Map.of("error", "项目名称不能为空"));
        }
        SystemConfig config = configRepository.findById(KEY_PROJECT_NAME)
                .orElse(new SystemConfig(KEY_PROJECT_NAME, json));
        config.setConfigValue(json);
        configRepository.save(config);
        return ResponseEntity.ok(Map.of("projectName", nameObj));
    }
}
