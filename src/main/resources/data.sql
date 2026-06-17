-- 疆红数创数据库初始化脚本
-- 密码 SHA-256("123456") = 8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92
INSERT IGNORE INTO users (username, password, email, phone, role, created_at, updated_at) VALUES
('admin', '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 'admin@xjredtravel.com', '13800138000', 'ADMIN', NOW(6), NOW(6)),
('testuser', '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 'test@xjredtravel.com', '13800138001', 'USER', NOW(6), NOW(6));
