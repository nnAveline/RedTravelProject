package com.aveline.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 首页控制器
 * 处理页面跳转和首页展示
 * 
 * @author aveline
 * @version 1.0.0
 * @since 2025-01-19
 */
@Controller
public class HomeController {
    
    // 首页、登录、地标、历史、关于 已由 Vue SPA 提供，见 SpaController 转发至 index.html

    /**
     * 注册页面
     * 
     * @return 注册页面模板
     */
    @GetMapping("/register")
    public String register() {
        return "register";
    }
    
    /**
     * AR导览页面（旧路由兼容）
     */
    @GetMapping("/ar-red-sites-map")
    public String arRedSitesMap() {
        return "ar-vr-red-sites-map";
    }

    @GetMapping("/displayThreePerson")
    public String displayThreePerson() {
        return "displayThreePerson";
    }

    /**
     * 通用景点详情页面（动态加载）
     * 接受id参数来显示不同景点的详情
     * 
     * @return 通用景点详情页面模板
     */
    @GetMapping("/landmark-detail")
    public String landmarkDetail() {
        return "landmark-detail";
    }
    
    /**
     * 库尔班·吐鲁木纪念馆详情页面（兼容旧路由）
     * 
     * @return 库尔班·吐鲁木纪念馆详情页面模板
     */
    @GetMapping("/landmark-kurban")
    public String landmarkKurban() {
        return "redirect:/landmark-detail?id=kurban";
    }
    
    /**
     * 克拉玛依一号井详情页面（兼容旧路由）
     * 
     * @return 重定向到通用详情页面
     */
    @GetMapping("/landmark-kelamayi")
    public String landmarkKelamayi() {
        return "redirect:/landmark-detail?id=kelamayi";
    }
    
    /**
     * 中国工农红军西路军总支队纪念馆详情页面（兼容旧路由）
     * 
     * @return 重定向到通用详情页面
     */
    @GetMapping("/landmark-xijun")
    public String landmarkXijun() {
        return "redirect:/landmark-detail?id=xijun";
    }
    
    /**
     * 和硕县马兰红山军博园详情页面（兼容旧路由）
     * 
     * @return 重定向到通用详情页面
     */
    @GetMapping("/landmark-malan")
    public String landmarkMalan() {
        return "redirect:/landmark-detail?id=malan";
    }
    
    /**
     * 新疆兵团军垦博物馆详情页面（兼容旧路由）
     * 
     * @return 重定向到通用详情页面
     */
    @GetMapping("/landmark-junken")
    public String landmarkJunken() {
        return "redirect:/landmark-detail?id=junken";
    }
    
    /**
     * 三五九旅屯垦纪念馆详情页面（兼容旧路由）
     * 
     * @return 重定向到通用详情页面
     */
    @GetMapping("/landmark-sanwu")
    public String landmarkSanwu() {
        return "redirect:/landmark-detail?id=sanwu";
    }
    
    /**
     * 测试图片映射页面
     * 
     * @return 测试图片映射页面模板
     */
    @GetMapping("/test-image-mapping")
    public String testImageMapping() {
        return "test-image-mapping";
    }
    
    /**
     * 模态框数据调试页面
     * 
     * @return 模态框数据调试页面模板
     */
    @GetMapping("/test-modal-debug")
    public String testModalDebug() {
        return "test-modal-debug";
    }
}
