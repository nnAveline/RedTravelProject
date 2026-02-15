-- 疆行漫记 - MySQL 建表脚本（与 JPA 实体对应）
-- 若使用 spring.jpa.hibernate.ddl-auto=update，Hibernate 会自动建表/更新，本文件供手动执行或参考。
-- 数据库：xjredtravel，字符集建议 utf8mb4。

-- 用户表（对应 entity.User）
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(64) NOT NULL COMMENT '用户名',
    password VARCHAR(255) NOT NULL COMMENT '密码（加密存储）',
    email VARCHAR(128) NOT NULL COMMENT '邮箱',
    phone VARCHAR(32) NOT NULL COMMENT '手机号',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT '创建时间',
    updated_at DATETIME(6) NULL ON UPDATE CURRENT_TIMESTAMP(6) COMMENT '更新时间',
    UNIQUE KEY uk_phone (phone),
    KEY idx_username (username),
    KEY idx_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';
