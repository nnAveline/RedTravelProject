package com.aveline.controller.api;

import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * 静态资源文件列表 API（供前端动态展示 models/images/videos，参考小诺框架按模块提供接口）
 * 仅允许列出白名单目录，避免暴露 build 产物等。
 */
@RestController
@RequestMapping("/api/static-files")
public class StaticFilesApiController {

    private static final Set<String> ALLOWED_DIRS = Set.of("models", "images", "videos");

    private final ResourcePatternResolver resourcePatternResolver;

    public StaticFilesApiController(ResourcePatternResolver resourcePatternResolver) {
        this.resourcePatternResolver = resourcePatternResolver;
    }

    /**
     * 列出指定静态子目录下的文件名（仅支持 models、images、videos）
     *
     * @param dir 目录名：models | images | videos
     * @return 文件名列表，如 ["工农红军.glb"]
     */
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<String>> list(@RequestParam(defaultValue = "models") String dir) {
        if (!ALLOWED_DIRS.contains(dir)) {
            return ResponseEntity.badRequest().build();
        }
        Set<String> names = new TreeSet<>();
        // 1) 打包进 classpath 的资源（生产环境 static/{dir}）
        try {
            Resource[] resources = resourcePatternResolver.getResources("classpath:static/" + dir + "/*");
            for (Resource r : resources) {
                if (r.isReadable() && r.getFilename() != null) {
                    names.add(r.getFilename());
                }
            }
        } catch (IOException e) {
            // 忽略，继续扫开发目录
        }
        // 2) 开发环境：frontend/public/{dir}（WebConfig 同源映射，方便模型/图片/视频直接发现）
        Path devDir = Path.of(System.getProperty("user.dir"), "frontend", "public", dir);
        if (Files.isDirectory(devDir)) {
            try (var files = Files.list(devDir)) {
                files.filter(Files::isRegularFile)
                        .map(p -> p.getFileName().toString())
                        .forEach(names::add);
            } catch (IOException e) {
                // 忽略
            }
        }
        return ResponseEntity.ok(new ArrayList<>(names));
    }
}
