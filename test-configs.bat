@echo off
echo =================================
echo Spring Boot配置文件测试脚本
echo =================================

echo 1. 测试开发环境配置（默认）
echo 启动命令: mvn spring-boot:run
echo 使用配置: application.yml
echo 特点: 详细SQL日志，禁用缓存，DEBUG级别日志
echo.
echo 按任意键启动开发环境...
pause >nul

echo 正在启动开发环境...
start "开发环境" cmd /k "mvn spring-boot:run"

echo.
echo 2. 测试生产环境配置
echo 启动命令: java -jar -Dspring.profiles.active=prod target/xjredtravel-springboot-1.0.0.jar
echo 使用配置: application.yml + application-prod.yml
echo 特点: 关闭SQL日志，启用缓存，INFO级别日志，输出到文件
echo.
echo 按任意键启动生产环境...
pause >nul

echo 正在启动生产环境...
start "生产环境" cmd /k "java -jar -Dspring.profiles.active=prod target/xjredtravel-springboot-1.0.0.jar"

echo.
echo =================================
echo 配置测试说明
echo =================================
echo 开发环境访问: http://localhost:8080/travel
echo 生产环境访问: http://localhost:8080/travel
echo.
echo 观察差异:
echo 1. 启动日志中的 "The following profiles are active: xxx"
echo 2. SQL日志的详细程度
echo 3. 缓存设置的影响
echo 4. 日志输出位置
echo =================================
pause
