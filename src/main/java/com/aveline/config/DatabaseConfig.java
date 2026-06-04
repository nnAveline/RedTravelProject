package com.aveline.config;

import java.sql.Connection;
import java.sql.SQLException;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * 数据库配置和连接测试
 * 
 * @author aveline
 * @version 1.0.0
 * @since 2025-01-19
 */
@Component
public class DatabaseConfig implements CommandLineRunner {

    @Autowired
    private DataSource dataSource;

    @Override
    public void run(String... args) throws Exception {
        testDatabaseConnection();
    }

    /**
     * 测试数据库连接
     */
    private void testDatabaseConnection() {
        try (Connection connection = dataSource.getConnection()) {
            System.out.println("=================================");
            System.out.println("✅ MySQL数据库连接成功！");
            System.out.println("数据库URL: " + connection.getMetaData().getURL());
            System.out.println("数据库产品: " + connection.getMetaData().getDatabaseProductName());
            System.out.println("数据库版本: " + connection.getMetaData().getDatabaseProductVersion());
            System.out.println("驱动版本: " + connection.getMetaData().getDriverVersion());
            System.out.println("=================================");
        } catch (SQLException e) {
            System.err.println("❌ MySQL数据库连接失败！");
            System.err.println("错误信息: " + e.getMessage());
            System.err.println("请检查数据库配置和网络连接");
            System.err.println("=================================");
        }
    }
}
