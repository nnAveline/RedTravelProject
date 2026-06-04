package com.aveline;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 疆红数创 - Spring Boot 主启动类
 * 
 * @author aveline
 * @version 1.0.0
 * @since 2025-01-19
 */

@SpringBootApplication
public class XjRedTravelApplication {

    public static void main(String[] args) {
        SpringApplication.run(XjRedTravelApplication.class, args);
        System.out.println("=================================");
        System.out.println("疆红数创启动成功！");
        System.out.println("访问地址: http://localhost:8080/travel");
        System.out.println("=================================");
    }
}
