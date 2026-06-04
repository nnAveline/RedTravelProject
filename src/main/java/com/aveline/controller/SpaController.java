package com.aveline.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * SPA 回退：Vue Router 路由由前端处理，后端对非 API、非静态资源请求返回 index.html
 */
@Controller
public class SpaController {

    @GetMapping(value = {
        "/",
        "/landmarks",
        "/landmarks/**",
        "/history",
        "/about",
        "/ar",
        "/login",
        "/qa",
        "/profile",
        "/routes",
        "/routes/**",
        "/admin",
        "/admin/**",
        "/travel",
        "/travel/**"
    })
    public String forwardToSpa() {
        return "forward:/index.html";
    }
}
