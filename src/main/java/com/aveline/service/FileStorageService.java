package com.aveline.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileStorageService {

    private static final Set<String> ALLOWED = Set.of("image/jpeg", "image/png", "image/webp", "image/jpg");
    private static final long MAX_BYTES = 5L * 1024 * 1024;

    private final Path uploadRoot;
    private final String publicPrefix;

    public FileStorageService(
            @Value("${app.upload.dir:./data/uploads}") String uploadDir,
            @Value("${app.upload.public-prefix:/travel/uploads}") String publicPrefix) throws IOException {
        this.uploadRoot = Path.of(uploadDir).toAbsolutePath().normalize();
        this.publicPrefix = publicPrefix.endsWith("/") ? publicPrefix.substring(0, publicPrefix.length() - 1) : publicPrefix;
        Files.createDirectories(this.uploadRoot);
    }

    public Path getUploadRoot() {
        return uploadRoot;
    }

    public String storeLandmarkImage(String landmarkId, String folder, MultipartFile file) throws IOException {
        validate(file);
        String ext = extension(file.getOriginalFilename());
        String filename = UUID.randomUUID() + ext;
        String dirName = effectiveDirName(landmarkId, folder);
        Path dir = uploadRoot.resolve("landmarks").resolve(dirName);
        Files.createDirectories(dir);
        Path target = dir.resolve(filename);
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }
        String relative = "landmarks/" + dirName + "/" + filename;
        return publicPrefix + "/" + relative.replace('\\', '/');
    }

    public String relativeStoragePath(String landmarkId, String folder, String filename) {
        String dirName = effectiveDirName(landmarkId, folder);
        return "landmarks/" + dirName + "/" + filename;
    }

    public void renameLandmarkImageFolder(String oldDirName, String newDirName) throws IOException {
        if (oldDirName == null || oldDirName.isBlank() || newDirName == null || newDirName.isBlank()) return;
        if (oldDirName.equals(newDirName)) return;

        Path oldDir = uploadRoot.resolve("landmarks").resolve(oldDirName);
        if (!Files.isDirectory(oldDir)) return;

        Path newDir = uploadRoot.resolve("landmarks").resolve(newDirName);
        if (Files.exists(newDir)) {
            throw new IllegalArgumentException("目标上传目录已存在: " + newDirName);
        }
        Files.move(oldDir, newDir);
    }

    public String effectiveDirName(String landmarkId, String folder) {
        String sanitized = sanitizeFolderName(folder);
        return sanitized.isBlank() ? landmarkId : sanitized;
    }

    public String getPublicPrefix() {
        return publicPrefix;
    }

    private String sanitizeFolderName(String folder) {
        if (folder == null) return "";
        return folder.trim()
                .replaceAll("[\\\\/:*?\"<>|]", "_")
                .replaceAll("\\s+", "_");
    }

    public void deleteFile(String storagePath) {
        if (storagePath == null || storagePath.isBlank()) return;
        Path p = uploadRoot.resolve(storagePath).normalize();
        if (p.startsWith(uploadRoot)) {
            try {
                Files.deleteIfExists(p);
            } catch (IOException ignored) {
            }
        }
    }

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("文件不能为空");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("文件不能超过 5MB");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED.contains(contentType.toLowerCase())) {
            throw new IllegalArgumentException("仅支持 jpg/png/webp 图片");
        }
    }

    private String extension(String name) {
        if (name == null) return ".jpg";
        int dot = name.lastIndexOf('.');
        if (dot < 0) return ".jpg";
        String ext = name.substring(dot).toLowerCase();
        return ext.matches("\\.(jpg|jpeg|png|webp)") ? ext : ".jpg";
    }
}
