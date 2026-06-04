package com.aveline.controller.api.admin;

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

@RestController
@RequestMapping("/api/admin/config")
public class AdminConfigController {

    private static final String KEY_PROJECT_NAME = "project_name";

    private final SystemConfigRepository configRepository;

    public AdminConfigController(SystemConfigRepository configRepository) {
        this.configRepository = configRepository;
    }

    @GetMapping(value = "/project-name", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, String>> getProjectName() {
        String value = configRepository.findById(KEY_PROJECT_NAME)
                .map(SystemConfig::getConfigValue)
                .orElse("");
        return ResponseEntity.ok(Map.of("projectName", value));
    }

    @PutMapping(value = "/project-name", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, String>> updateProjectName(@RequestBody Map<String, String> body) {
        String name = body.getOrDefault("projectName", "").trim();
        if (name.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "项目名称不能为空"));
        }
        SystemConfig config = configRepository.findById(KEY_PROJECT_NAME)
                .orElse(new SystemConfig(KEY_PROJECT_NAME, name));
        config.setConfigValue(name);
        configRepository.save(config);
        return ResponseEntity.ok(Map.of("projectName", name));
    }
}
