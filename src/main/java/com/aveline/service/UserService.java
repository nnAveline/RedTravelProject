package com.aveline.service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aveline.entity.User;
import com.aveline.entity.UserRole;
import com.aveline.repository.UserRepository;

/**
 * 用户业务逻辑层
 * 
 * @author aveline
 * @version 1.0.0
 * @since 2025-01-19
 */
@Service
@Transactional
public class UserService {
    
    @Autowired
    private UserRepository userRepository;
    
    /**
     * 用户登录
     * 验证手机号和密码是否匹配
     * 
     * @param phone 手机号
     * @param password 密码
     * @return 用户信息，验证失败返回null
     */
    public User login(String phone, String password) {
        String hashedPassword = sha256(password);
        Optional<User> userOpt = userRepository.findByPhone(phone);
        
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            if (hashedPassword.equals(user.getPassword())) {
                return user;
            }
        }
        return null;
    }
    
    /**
     * 用户注册
     * 创建新用户，手机号不能已存在
     * 
     * @param phone 手机号
     * @param password 密码
     * @return 注册成功返回用户信息，手机号已存在返回null
     */
    public User register(String phone, String password) {
        if (userRepository.existsByPhone(phone)) {
            return null;
        }
        
        String hashedPassword = sha256(password);
        User newUser = new User();
        newUser.setUsername(phone);
        newUser.setPassword(hashedPassword);
        newUser.setEmail(phone + "@example.com");
        newUser.setPhone(phone);
        newUser.setRole(UserRole.USER);
        return userRepository.save(newUser);
    }
    
    /**
     * 兼容旧接口：登录或注册
     * 如果用户存在则验证密码登录，如果不存在则创建新用户
     * 
     * @param phone 手机号
     * @param password 密码
     * @return 用户信息
     * @throws IllegalArgumentException 密码错误时抛出异常
     */
    public User loginOrRegister(String phone, String password) {
        String hashedPassword = sha256(password);
        Optional<User> existingUser = userRepository.findByPhone(phone);
        
        if (existingUser.isPresent()) {
            User user = existingUser.get();
            if (hashedPassword.equals(user.getPassword())) {
                return user;
            } else {
                throw new IllegalArgumentException("密码错误");
            }
        } else {
            User newUser = new User();
            newUser.setUsername(phone);
            newUser.setPassword(hashedPassword);
            newUser.setEmail(phone + "@example.com");
            newUser.setPhone(phone);
            newUser.setRole(UserRole.USER);
            return userRepository.save(newUser);
        }
    }
    
    /**
     * 根据手机号查找用户
     * 
     * @param phone 手机号
     * @return 用户信息
     */
    public Optional<User> findByPhone(String phone) {
        return userRepository.findByPhone(phone);
    }
    
    /**
     * 根据邮箱查找用户
     * 
     * @param email 邮箱
     * @return 用户信息
     */
    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }
    
    /**
     * 更新用户密码
     * 
     * @param phone 手机号
     * @param newPassword 新密码
     * @return 是否更新成功
     */
    public boolean updatePassword(String phone, String newPassword) {
        Optional<User> userOpt = userRepository.findByPhone(phone);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            user.setPassword(sha256(newPassword));
            userRepository.save(user);
            return true;
        }
        return false;
    }
    
    /**
     * 根据邮箱更新密码（忘记密码功能）
     * 
     * @param email 邮箱
     * @param newPassword 新密码
     * @return 是否更新成功
     */
    public boolean updatePasswordByEmail(String email, String newPassword) {
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            user.setPassword(sha256(newPassword));
            userRepository.save(user);
            return true;
        }
        return false;
    }
    
    /**
     * 检查手机号是否已存在
     * 
     * @param phone 手机号
     * @return 是否存在
     */
    public boolean existsByPhone(String phone) {
        return userRepository.existsByPhone(phone);
    }
    
    /**
     * 检查邮箱是否已存在
     * 
     * @param email 邮箱
     * @return 是否存在
     */
    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }
    
    /**
     * 保存用户
     * 
     * @param user 用户信息
     * @return 保存后的用户信息
     */
    public User save(User user) {
        return userRepository.save(user);
    }
    
    /**
     * 供数据迁移等模块使用的密码哈希（SHA-256）
     */
    public String hashPasswordPublic(String input) {
        return sha256(input);
    }
    
    /**
     * SHA-256密码加密
     * 
     * @param input 原始密码
     * @return 加密后的密码
     */
    private String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException | java.io.UnsupportedEncodingException e) {
            throw new RuntimeException("密码加密失败", e);
        }
    }
}
