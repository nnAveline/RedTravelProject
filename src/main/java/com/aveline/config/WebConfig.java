package com.aveline.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.aveline.service.FileStorageService;

/**
 * Web配置类
 * 配置静态资源处理
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Autowired
    private FileStorageService fileStorageService;

    @Value("${app.upload.public-prefix:/travel/uploads}")
    private String uploadPublicPrefix;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String projectPath = System.getProperty("user.dir");
        String frontendImagesPath = "file:" + projectPath + "/frontend/public/images/";
        String frontendModelsPath = "file:" + projectPath + "/frontend/public/models/";
        String frontendVideosPath = "file:" + projectPath + "/frontend/public/videos/";

        registry.addResourceHandler("/assets/**")
                .addResourceLocations("classpath:/static/assets/")
                .setCachePeriod(0);

        registry.addResourceHandler("/travel/assets/**")
                .addResourceLocations("classpath:/static/assets/")
                .setCachePeriod(0);

        registry.addResourceHandler("/images/**")
                .addResourceLocations(frontendImagesPath, "classpath:/static/images/")
                .setCachePeriod(0);

        registry.addResourceHandler("/travel/images/**")
                .addResourceLocations(frontendImagesPath, "classpath:/static/images/")
                .setCachePeriod(0);

        // 注意：应用 context-path=/travel，Tomcat 剥掉前缀后 Spring 看到的是不带 /travel 的路径，
        // 因此每个 handler 都同时注册「不带前缀」与「带前缀」两种模式（与上方 assets/images 保持一致）。
        registry.addResourceHandler("/models/**", "/travel/models/**")
                .addResourceLocations(frontendModelsPath, "classpath:/static/models/")
                .setCachePeriod(0);

        registry.addResourceHandler("/videos/**", "/travel/videos/**")
                .addResourceLocations(frontendVideosPath, "classpath:/static/videos/")
                .setCachePeriod(0);

        registry.addResourceHandler("/fonts/**", "/travel/fonts/**")
                .addResourceLocations("classpath:/static/fonts/")
                .setCachePeriod(0);

        String prefix = uploadPublicPrefix.startsWith("/travel")
                ? uploadPublicPrefix.substring("/travel".length())
                : uploadPublicPrefix;
        if (!prefix.startsWith("/")) prefix = "/" + prefix;
        String uploadLocation = "file:" + fileStorageService.getUploadRoot().toString().replace('\\', '/') + "/";
        registry.addResourceHandler(prefix + "/**")
                .addResourceLocations(uploadLocation)
                .setCachePeriod(0);

        registry.addResourceHandler("/css/**")
                .addResourceLocations("classpath:/static/css/")
                .setCachePeriod(0);

        registry.addResourceHandler("/js/**")
                .addResourceLocations("classpath:/static/js/")
                .setCachePeriod(0);

        // SPA 入口 index.html（前端路由回退到它）
        registry.addResourceHandler("/index.html", "/travel/index.html")
                .addResourceLocations("classpath:/static/")
                .setCachePeriod(0);

        registry.addResourceHandler("/favicon.ico")
                .addResourceLocations("file:" + projectPath + "/frontend/public/", "classpath:/static/")
                .setCachePeriod(0);
    }
}

