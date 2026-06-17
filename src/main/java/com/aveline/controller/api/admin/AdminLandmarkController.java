package com.aveline.controller.api.admin;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.aveline.entity.Landmark;
import com.aveline.entity.LandmarkImage;
import com.aveline.repository.LandmarkImageRepository;
import com.aveline.repository.LandmarkRepository;
import com.aveline.service.FileStorageService;
import com.aveline.service.LandmarkContentService;

@RestController
@RequestMapping("/api/admin/landmarks")
public class AdminLandmarkController {

    private static final int MAX_IMAGES = 10;

    private final LandmarkContentService landmarkContentService;
    private final LandmarkImageRepository landmarkImageRepository;
    private final FileStorageService fileStorageService;
    private final LandmarkRepository landmarkRepository;

    public AdminLandmarkController(LandmarkContentService landmarkContentService,
                                   LandmarkImageRepository landmarkImageRepository,
                                   FileStorageService fileStorageService,
                                   LandmarkRepository landmarkRepository) {
        this.landmarkContentService = landmarkContentService;
        this.landmarkImageRepository = landmarkImageRepository;
        this.fileStorageService = fileStorageService;
        this.landmarkRepository = landmarkRepository;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<Map<String, Object>> result = landmarkContentService.listAdmin(PageRequest.of(page, size));
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("content", result.getContent());
        body.put("totalElements", result.getTotalElements());
        body.put("totalPages", result.getTotalPages());
        body.put("page", result.getNumber());
        return ResponseEntity.ok(body);
    }

    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> get(@PathVariable String id) {
        return landmarkContentService.getAdmin(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> create(@RequestBody Map<String, Object> body) {
        try {
            return ResponseEntity.ok(landmarkContentService.create(body));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> update(@PathVariable String id, @RequestBody Map<String, Object> body) {
        try {
            return ResponseEntity.ok(landmarkContentService.update(id, body));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> disable(@PathVariable String id) {
        try {
            landmarkContentService.disable(id);
            return ResponseEntity.ok(Map.of("ok", true));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping(value = "/{id}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadImage(
            @PathVariable String id,
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "false") boolean cover) throws IOException {
        long count = landmarkImageRepository.countByLandmarkId(id);
        if (count >= MAX_IMAGES) {
            return ResponseEntity.badRequest().body(Map.of("error", "每个景点最多 " + MAX_IMAGES + " 张图片"));
        }
        Landmark landmark = landmarkRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("景点不存在"));
        String folder = landmark.getFolder();
        String url = fileStorageService.storeLandmarkImage(id, folder, file);
        String filename = url.substring(url.lastIndexOf('/') + 1);
        String storagePath = fileStorageService.relativeStoragePath(id, folder, filename);
        boolean setCover = cover || count == 0;
        LandmarkImage image = landmarkContentService.addImage(id, url, storagePath, setCover, (int) count);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", image.getId());
        res.put("url", image.getUrl());
        res.put("cover", image.getCover());
        res.put("sortOrder", image.getSortOrder());
        return ResponseEntity.ok(res);
    }

    @PutMapping(value = "/{id}/images/order", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> reorderImages(@PathVariable String id, @RequestBody List<Map<String, Object>> items) {
        try {
            landmarkContentService.updateImageOrder(id, items);
            return ResponseEntity.ok(Map.of("ok", true));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}/images/{imageId}")
    public ResponseEntity<?> deleteImage(@PathVariable String id, @PathVariable Long imageId) {
        try {
            landmarkContentService.deleteImage(id, imageId, fileStorageService);
            return ResponseEntity.ok(Map.of("ok", true));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
