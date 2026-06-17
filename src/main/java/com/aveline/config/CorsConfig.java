package com.aveline.config;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * CORS 配置，允许 Vue 开发服务器 (Vite) 调用后端 API。
 * 生产域名通过 app.cors.allowed-origins 配置（逗号分隔）。
 */
@Configuration
public class CorsConfig {

    @Value("${app.cors.allowed-origins:}")
    private String allowedOriginsProperty;

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowCredentials(true);

        // 精确匹配的域名（本地开发）
        List<String> origins = new ArrayList<>(List.of(
            "http://localhost:5173", "http://127.0.0.1:5173",
            "http://localhost:5174", "http://127.0.0.1:5174",
            "http://localhost:5177", "http://127.0.0.1:5177",
            "http://localhost:8080", "http://127.0.0.1:8080",
            "http://localhost:8088", "http://127.0.0.1:8088",
            "http://localhost:80",   "http://127.0.0.1:80",
            "https://travelapi.lztl.cn"
        ));
        config.setAllowedOrigins(origins);

        // 域名模式匹配（生产环境）：覆盖 *.lztl.cn 下所有子域名
        List<String> originPatterns = new ArrayList<>(List.of(
            "https://*.lztl.cn",
            "http://*.lztl.cn"
        ));

        if (allowedOriginsProperty != null && !allowedOriginsProperty.isBlank()) {
            for (String item : allowedOriginsProperty.split(",")) {
                String trimmed = item.trim();
                if (trimmed.isEmpty()) continue;
                if (trimmed.contains("*")) {
                    originPatterns.add(trimmed);
                } else {
                    origins.add(trimmed);
                }
            }
        }

        config.setAllowedOriginPatterns(originPatterns);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setExposedHeaders(List.of("Set-Cookie"));
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
