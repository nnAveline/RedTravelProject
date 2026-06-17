package com.aveline.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfigurationSource;

/**
 * Spring Security 安全配置
 * 
 * @author aveline
 * @version 1.0.0
 * @since 2025-01-19
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, CorsConfigurationSource corsConfigurationSource) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource))
            .authorizeHttpRequests(authz -> authz
                // 允许访问静态资源（含 Vue 构建产物 /assets/**，否则会导致"重定向太多"）
                .requestMatchers("/images/**", "/css/**", "/js/**", "/videos/**", "/assets/**", "/favicon.ico").permitAll()
                // 允许访问首页和登录页面
                .requestMatchers("/", "/login", "/register").permitAll()
                // 允许访问所有公开页面
                .requestMatchers("/ar-red-sites-map", "/displayThreePerson", "/landmarks", "/history", "/about").permitAll()
                // 允许访问所有景点详情页面（新旧路由）
                .requestMatchers("/landmark-detail", "/landmark-*").permitAll()
                // 允许访问测试页面
                .requestMatchers("/test-*").permitAll()
                // 公开 API（游客可访问）
                .requestMatchers("/api/landmarks/**", "/api/history/**", "/api/qa/**", "/api/quiz/**", "/api/reviews/**", "/api/config/**", "/api/static-files").permitAll()
                .requestMatchers("/api/routes/generate").permitAll()
                .requestMatchers("/api/login", "/api/register", "/api/logout", "/api/getSession", "/api/auth/me", "/api/resetPassword").permitAll()
                // 路线 API 的登录/归属校验由 RoutesApiController 基于 session 处理
                .requestMatchers("/api/routes/**").permitAll()
                // 管理员 API 由 AdminAuthInterceptor 基于 session 里的 role 二次校验
                .requestMatchers("/api/admin/**").permitAll()
                // SPA 与页面均放行，避免 formLogin 对根路径 /travel/ 触发重定向导致"重定向太多"
                .anyRequest().permitAll()
            )
            // SPA 使用前端登录页，不启用服务端 form 登录，避免未认证时重定向到 /login 引发循环
            .formLogin(form -> form.disable())
            .logout(logout -> logout
                .logoutUrl("/api/logout")
                .logoutSuccessUrl("/")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            )
            .csrf(csrf -> csrf.disable()) // 禁用CSRF以便API调用
            .sessionManagement(session -> session
                .maximumSessions(1)
                .maxSessionsPreventsLogin(false)
            );

        return http.build();
    }
}
