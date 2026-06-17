package com.aveline.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.aveline.entity.User;
import com.aveline.entity.UserRole;
import com.aveline.service.UserService;

import jakarta.servlet.http.HttpSession;

/**
 * 认证控制器
 * 处理用户登录、注册、密码管理等功能
 * 
 * @author aveline
 * @version 1.0.0
 * @since 2025-01-19
 */
@Controller
@RequestMapping("/api")
public class AuthController {
    
    @Autowired
    private UserService userService;
    
    /**
     * 用户登录接口
     * 
     * @param phone 手机号
     * @param password 密码
     * @param session HTTP会话
     * @return JSON响应
     */
    @PostMapping("/login")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> login(
            @RequestParam String phone,
            @RequestParam String password,
            HttpSession session) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            final String phoneTrimmed = (phone == null) ? null : phone.trim();
            if (phoneTrimmed == null || phoneTrimmed.isEmpty()) {
                response.put("code", 400);
                response.put("message", "手机号不能为空");
                return ResponseEntity.badRequest().body(response);
            }
            
            if (password == null || password.trim().isEmpty()) {
                response.put("code", 400);
                response.put("message", "密码不能为空");
                return ResponseEntity.badRequest().body(response);
            }
            
            if (!phoneTrimmed.matches("^1\\d{10}$")) {
                response.put("code", 400);
                response.put("message", "手机号格式不正确");
                return ResponseEntity.badRequest().body(response);
            }
            
            User user = userService.login(phoneTrimmed, password);
            
            if (user == null) {
                response.put("code", 401);
                response.put("message", "手机号或密码错误");
                return ResponseEntity.status(401).body(response);
            }
            
            session.setAttribute("username", user.getPhone());
            session.setAttribute("userId", user.getId());
            session.setAttribute("role", user.getRole() != null ? user.getRole() : UserRole.USER);
            
            response.put("code", 200);
            response.put("message", "登录成功");
            response.put("user", Map.of(
                "id", user.getId(),
                "username", user.getUsername(),
                "phone", user.getPhone(),
                "role", user.getRole() != null ? user.getRole().name() : UserRole.USER.name()
            ));
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", "服务器内部错误: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    /**
     * 用户注册接口
     * 
     * @param phone 手机号
     * @param password 密码
     * @param session HTTP会话
     * @return JSON响应
     */
    @PostMapping("/register")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> register(
            @RequestParam String phone,
            @RequestParam String password,
            HttpSession session) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            final String phoneTrimmed = (phone == null) ? null : phone.trim();
            if (phoneTrimmed == null || phoneTrimmed.isEmpty()) {
                response.put("code", 400);
                response.put("message", "手机号不能为空");
                return ResponseEntity.badRequest().body(response);
            }
            
            if (password == null || password.trim().isEmpty()) {
                response.put("code", 400);
                response.put("message", "密码不能为空");
                return ResponseEntity.badRequest().body(response);
            }
            
            if (!phoneTrimmed.matches("^1\\d{10}$")) {
                response.put("code", 400);
                response.put("message", "手机号格式不正确");
                return ResponseEntity.badRequest().body(response);
            }
            
            User user = userService.register(phoneTrimmed, password);
            
            if (user == null) {
                response.put("code", 409);
                response.put("message", "该手机号已注册，请直接登录");
                return ResponseEntity.status(409).body(response);
            }
            
            session.setAttribute("username", user.getPhone());
            session.setAttribute("userId", user.getId());
            session.setAttribute("role", user.getRole() != null ? user.getRole() : UserRole.USER);
            
            response.put("code", 200);
            response.put("message", "注册成功");
            response.put("user", Map.of(
                "id", user.getId(),
                "username", user.getUsername(),
                "phone", user.getPhone(),
                "role", user.getRole() != null ? user.getRole().name() : UserRole.USER.name()
            ));
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", "服务器内部错误: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    /**
     * 当前登录用户（含角色，供管理后台路由守卫）
     */
    @GetMapping("/auth/me")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> authMe(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("error", "unauthorized"));
        }
        Object role = session.getAttribute("role");
        String roleName = role instanceof UserRole ur ? ur.name()
                : role != null ? role.toString() : UserRole.USER.name();
        Map<String, Object> res = new HashMap<>();
        res.put("userId", userId);
        res.put("phone", session.getAttribute("username"));
        res.put("role", roleName);
        return ResponseEntity.ok(res);
    }
    
    /**
     * 获取当前会话信息
     * 
     * @param session HTTP会话
     * @return JSON响应
     */
    @GetMapping("/getSession")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getSession(HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        
        String username = (String) session.getAttribute("username");
        Long userId = (Long) session.getAttribute("userId");
        
        if (userId != null) {
            Object role = session.getAttribute("role");
            response.put("code", 200);
            response.put("message", "success");
            response.put("userId", userId);
            response.put("username", username);
            response.put("phone", username);
            if (role != null) {
                response.put("role", role instanceof UserRole ur ? ur.name() : role.toString());
            }
            return ResponseEntity.ok(response);
        } else {
            response.put("code", 401);
            response.put("message", "no user logged in");
            return ResponseEntity.status(401).body(response);
        }
    }
    
    /**
     * 更新密码接口
     * 
     * @param phone 手机号
     * @param password 新密码
     * @param session HTTP会话
     * @return JSON响应
     */
    @PostMapping("/updatePassword")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> updatePassword(
            @RequestParam String phone,
            @RequestParam String password,
            HttpSession session) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            final String phoneTrimmed = (phone == null) ? null : phone.trim();
            if (phoneTrimmed == null || phoneTrimmed.isEmpty()) {
                response.put("code", 400);
                response.put("message", "手机号不能为空");
                return ResponseEntity.badRequest().body(response);
            }
            if (!phoneTrimmed.matches("^1\\d{10}$")) {
                response.put("code", 400);
                response.put("message", "手机号格式不正确");
                return ResponseEntity.badRequest().body(response);
            }
            if (password == null || password.trim().isEmpty()) {
                response.put("code", 400);
                response.put("message", "密码不能为空");
                return ResponseEntity.badRequest().body(response);
            }
            // 校验当前登录用户只能修改自己的密码
            String sessionPhone = (String) session.getAttribute("username");
            if (sessionPhone == null || !sessionPhone.equals(phoneTrimmed)) {
                response.put("code", 403);
                response.put("message", "只能修改当前登录用户的密码");
                return ResponseEntity.status(403).body(response);
            }

            // 更新密码
            boolean success = userService.updatePassword(phoneTrimmed, password);
            
            if (success) {
                // 更新会话
                session.setAttribute("username", phone.trim());
                response.put("code", 200);
                response.put("message", "密码更新成功");
                return ResponseEntity.ok(response);
            } else {
                response.put("code", 404);
                response.put("message", "用户不存在");
                return ResponseEntity.status(404).body(response);
            }
            
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", "服务器内部错误: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    /**
     * 忘记密码接口（通过手机号重置）
     * 
     * @param phone 手机号
     * @param password 新密码
     * @return JSON响应
     */
    @PostMapping("/resetPassword")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> resetPassword(
            @RequestParam String phone,
            @RequestParam String password) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            final String phoneTrimmed = (phone == null) ? null : phone.trim();
            if (phoneTrimmed == null || phoneTrimmed.isEmpty()) {
                response.put("code", 400);
                response.put("message", "手机号不能为空");
                return ResponseEntity.badRequest().body(response);
            }
            
            if (password == null || password.trim().isEmpty()) {
                response.put("code", 400);
                response.put("message", "新密码不能为空");
                return ResponseEntity.badRequest().body(response);
            }
            
            if (!phoneTrimmed.matches("^1\\d{10}$")) {
                response.put("code", 400);
                response.put("message", "手机号格式不正确");
                return ResponseEntity.badRequest().body(response);
            }
            
            boolean success = userService.updatePassword(phoneTrimmed, password);
            
            if (success) {
                response.put("code", 200);
                response.put("message", "密码重置成功，请使用新密码登录");
                return ResponseEntity.ok(response);
            } else {
                response.put("code", 404);
                response.put("message", "该手机号未注册");
                return ResponseEntity.status(404).body(response);
            }
            
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", "服务器内部错误: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    /**
     * 用户登出接口
     * 
     * @param session HTTP会话
     * @return JSON响应
     */
    @PostMapping("/logout")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> logout(HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // 清除会话
            session.invalidate();
            
            response.put("code", 200);
            response.put("message", "登出成功");
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", "服务器内部错误: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }
}
