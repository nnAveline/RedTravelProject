package com.aveline.controller.api;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.aveline.entity.SystemConfig;
import com.aveline.repository.SystemConfigRepository;
import com.aveline.util.JsonDataHelper;

@RestController
@RequestMapping("/api/config")
public class ConfigApiController {

    private static final String KEY_PROJECT_NAME = "project_name";

    private final SystemConfigRepository configRepository;

    public ConfigApiController(SystemConfigRepository configRepository) {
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
}
