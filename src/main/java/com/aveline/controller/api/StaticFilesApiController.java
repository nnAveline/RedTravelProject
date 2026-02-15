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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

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
     * @return 文件名列表，如 ["双耳彩陶罐.fbx", "棉棉.fbx"]
     */
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<String>> list(@RequestParam(defaultValue = "models") String dir) {
        if (!ALLOWED_DIRS.contains(dir)) {
            return ResponseEntity.badRequest().build();
        }
        String pattern = "classpath:static/" + dir + "/*";
        try {
            Resource[] resources = resourcePatternResolver.getResources(pattern);
            List<String> names = new ArrayList<>();
            for (Resource r : resources) {
                if (r.isReadable() && r.getFilename() != null) {
                    names.add(r.getFilename());
                }
            }
            Collections.sort(names);
            return ResponseEntity.ok(names);
        } catch (IOException e) {
            return ResponseEntity.ok(Collections.emptyList());
        }
    }
}
