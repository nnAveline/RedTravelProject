package com.aveline.controller.api;

import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.aveline.entity.SystemConfig;
import com.aveline.repository.SystemConfigRepository;

@RestController
@RequestMapping("/api/config")
public class ConfigApiController {

    private static final String KEY_PROJECT_NAME = "project_name";

    private final SystemConfigRepository configRepository;

    public ConfigApiController(SystemConfigRepository configRepository) {
        this.configRepository = configRepository;
    }

    @GetMapping(value = "/project-name", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, String>> getProjectName() {
        String value = configRepository.findById(KEY_PROJECT_NAME)
                .map(SystemConfig::getConfigValue)
                .orElse("");
        return ResponseEntity.ok(Map.of("projectName", value));
    }
}
