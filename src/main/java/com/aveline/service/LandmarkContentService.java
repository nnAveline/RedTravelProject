package com.aveline.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aveline.entity.Landmark;
import com.aveline.entity.LandmarkImage;
import com.aveline.mapper.LandmarkViewMapper;
import com.aveline.repository.LandmarkImageRepository;
import com.aveline.repository.LandmarkRepository;

@Service
@Transactional(readOnly = true)
public class LandmarkContentService {

    private static final Logger log = LoggerFactory.getLogger(LandmarkContentService.class);

    private final LandmarkRepository landmarkRepository;
    private final LandmarkImageRepository landmarkImageRepository;

    public LandmarkContentService(LandmarkRepository landmarkRepository,
                                  LandmarkImageRepository landmarkImageRepository) {
        this.landmarkRepository = landmarkRepository;
        this.landmarkImageRepository = landmarkImageRepository;
    }

    public List<Map<String, Object>> listEnabledRaw() {
        return landmarkRepository.findByEnabledTrueOrderBySortOrderAscIdAsc().stream()
                .map(LandmarkViewMapper::toListItem)
                .collect(Collectors.toList());
    }

    public Map<String, Object> getDetailRaw(String id) {
        return landmarkRepository.findWithImagesByIdAndEnabledTrue(id)
                .map(LandmarkViewMapper::toDetailMap)
                .orElse(null);
    }

    /** 内部使用（路线规划），含 disabled */
    public Map<String, Object> getDetailRawAny(String id) {
        return landmarkRepository.findWithImagesById(id)
                .map(LandmarkViewMapper::toDetailMap)
                .orElse(null);
    }

    public Page<Map<String, Object>> listAdmin(Pageable pageable) {
        return landmarkRepository.findAllByOrderBySortOrderAscIdAsc(pageable)
                .map(LandmarkViewMapper::toAdminMap);
    }

    public Optional<Map<String, Object>> getAdmin(String id) {
        return landmarkRepository.findWithImagesById(id).map(LandmarkViewMapper::toAdminMap);
    }

    @Transactional
    public Map<String, Object> create(Map<String, Object> body) {
        String id = String.valueOf(body.get("id")).trim();
        if (id.isBlank()) throw new IllegalArgumentException("id 不能为空");
        if (landmarkRepository.existsById(id)) throw new IllegalArgumentException("景点 id 已存在");
        Landmark lm = new Landmark();
        lm.setId(id);
        lm.setEnabled(true);
        lm.setSortOrder(0);
        lm.setVisitDurationMinutes(60);
        LandmarkViewMapper.applyLandmarkFromMap(lm, body);
        return LandmarkViewMapper.toAdminMap(landmarkRepository.save(lm));
    }

    @Transactional
    public Map<String, Object> update(String id, Map<String, Object> body) {
        Landmark lm = landmarkRepository.findWithImagesById(id)
                .orElseThrow(() -> new IllegalArgumentException("景点不存在"));
        String oldFolder = lm.getFolder();
        LandmarkViewMapper.applyLandmarkFromMap(lm, body);
        String newFolder = lm.getFolder();
        if (oldFolder != null && !oldFolder.isBlank()
                && newFolder != null && !newFolder.isBlank()
                && !oldFolder.equals(newFolder)) {
            renameLegacyFolderAndImages(oldFolder, newFolder, lm);
        }
        return LandmarkViewMapper.toAdminMap(landmarkRepository.save(lm));
    }

    private void renameLegacyFolderAndImages(String oldFolder, String newFolder, Landmark lm) {
        Path imagesRoot = Path.of(System.getProperty("user.dir"), "frontend", "public", "images");
        Path oldDir = imagesRoot.resolve(oldFolder);
        Path newDir = imagesRoot.resolve(newFolder);

        if (!Files.isDirectory(oldDir)) {
            return;
        }

        if (Files.exists(newDir)) {
            throw new IllegalArgumentException("目标文件夹已存在: " + newFolder);
        }

        try {
            // 重命名文件夹内的文件：将文件名中 _ 之前的部分替换为新文件夹名
            try (Stream<Path> files = Files.list(oldDir)) {
                for (Path file : files.toList()) {
                    String oldName = file.getFileName().toString();
                    int underscoreIdx = oldName.indexOf('_');
                    if (underscoreIdx > 0) {
                        String newName = newFolder + oldName.substring(underscoreIdx);
                        Files.move(file, oldDir.resolve(newName));
                    }
                }
            }

            // 重命名文件夹本身
            Files.move(oldDir, newDir);

            // 更新数据库中图片的 URL
            String oldUrlPrefix = "/travel/images/" + oldFolder + "/";
            String newUrlPrefix = "/travel/images/" + newFolder + "/";
            if (lm.getImages() != null) {
                for (LandmarkImage img : lm.getImages()) {
                    if (img.getUrl() != null && img.getUrl().startsWith(oldUrlPrefix)) {
                        img.setUrl(img.getUrl().replace(oldUrlPrefix, newUrlPrefix));
                    }
                }
            }

            log.info("重命名 legacy 图片文件夹成功: {} -> {}", oldFolder, newFolder);
        } catch (IOException e) {
            log.error("重命名 legacy 图片文件夹失败: {} -> {}", oldFolder, newFolder, e);
            throw new RuntimeException("重命名文件夹失败: " + e.getMessage(), e);
        }
    }

    @Transactional
    public void disable(String id) {
        Landmark lm = landmarkRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("景点不存在"));
        lm.setEnabled(false);
        landmarkRepository.save(lm);
    }

    @Transactional
    public LandmarkImage addImage(String landmarkId, String url, String storagePath, boolean cover, int sortOrder) {
        Landmark lm = landmarkRepository.findWithImagesById(landmarkId)
                .orElseThrow(() -> new IllegalArgumentException("景点不存在"));
        if (cover) {
            lm.getImages().forEach(img -> img.setCover(false));
        }
        LandmarkImage image = new LandmarkImage();
        image.setLandmark(lm);
        image.setUrl(url);
        image.setStoragePath(storagePath);
        image.setCover(cover);
        image.setSortOrder(sortOrder);
        lm.getImages().add(image);
        landmarkRepository.save(lm);
        return image;
    }

    @Transactional
    public void updateImageOrder(String landmarkId, List<Map<String, Object>> items) {
        Landmark lm = landmarkRepository.findWithImagesById(landmarkId)
                .orElseThrow(() -> new IllegalArgumentException("景点不存在"));
        for (Map<String, Object> item : items) {
            Long imageId = Long.valueOf(item.get("id").toString());
            lm.getImages().stream()
                    .filter(img -> img.getId().equals(imageId))
                    .findFirst()
                    .ifPresent(img -> {
                        if (item.containsKey("sortOrder") && item.get("sortOrder") instanceof Number n) {
                            img.setSortOrder(n.intValue());
                        }
                        if (item.containsKey("cover")) {
                            boolean isCover = Boolean.TRUE.equals(item.get("cover"));
                            if (isCover) lm.getImages().forEach(i -> i.setCover(false));
                            img.setCover(isCover);
                        }
                    });
        }
        landmarkRepository.save(lm);
    }

    @Transactional
    public void deleteImage(String landmarkId, Long imageId, FileStorageService fileStorageService) {
        LandmarkImage image = landmarkImageRepository.findByIdAndLandmarkId(imageId, landmarkId)
                .orElseThrow(() -> new IllegalArgumentException("图片不存在"));
        if (image.getStoragePath() != null && !image.getStoragePath().isBlank()) {
            fileStorageService.deleteFile(image.getStoragePath());
        }
        landmarkImageRepository.delete(image);
    }

    public long countEnabled() {
        return landmarkRepository.countByEnabledTrue();
    }

    public long countAll() {
        return landmarkRepository.count();
    }
}
