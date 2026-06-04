package com.aveline.controller.api.admin;

import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.aveline.service.DataImportExportService;

@RestController
@RequestMapping("/api/admin")
public class AdminImportExportController {

    private final DataImportExportService dataImportExportService;

    public AdminImportExportController(DataImportExportService dataImportExportService) {
        this.dataImportExportService = dataImportExportService;
    }

    @PostMapping(value = "/import/landmarks", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> importLandmarks() {
        return ResponseEntity.ok(dataImportExportService.importLandmarksFromClasspath());
    }

    @PostMapping(value = "/import/quiz", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> importQuiz() {
        return ResponseEntity.ok(dataImportExportService.importQuizFromClasspath());
    }

    @GetMapping(value = "/export/landmarks", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> exportLandmarks() {
        return ResponseEntity.ok(Map.of(
                "list", dataImportExportService.exportLandmarksListFormat(),
                "detail", dataImportExportService.exportLandmarksDetailFormat()
        ));
    }

    @GetMapping(value = "/export/quiz", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> exportQuiz() {
        return ResponseEntity.ok(dataImportExportService.exportQuiz());
    }
}
