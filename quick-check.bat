@echo off
chcp 65001 >nul
echo ========================================
echo 快速诊断脚本 - 检查修改是否生效
echo ========================================
echo.

echo [1/5] 检查关键文件是否存在...
if exist "src\main\resources\templates\landmarks.html" (
    echo ✓ landmarks.html 存在
) else (
    echo ✗ landmarks.html 不存在
    goto :error
)

if exist "src\main\resources\static\js\red_landmarks.js" (
    echo ✓ red_landmarks.js 存在
) else (
    echo ✗ red_landmarks.js 不存在
    goto :error
)

if exist "src\main\resources\static\images\sites" (
    echo ✓ sites 文件夹存在
) else (
    echo ✗ sites 文件夹不存在
    goto :error
)

echo.
echo [2/5] 检查代码修改是否正确...
findstr /C:"landmark['类型']" src\main\resources\templates\landmarks.html >nul
if %errorlevel% equ 0 (
    echo ✓ 代码包含中文字段访问
) else (
    echo ✗ 代码未包含中文字段访问
    echo   请确认 landmarks.html 已保存最新修改
    goto :error
)

findstr /C:"imageUrls.png" src\main\resources\templates\landmarks.html >nul
if %errorlevel% equ 0 (
    echo ✓ 代码支持PNG格式
) else (
    echo ✗ 代码不支持PNG格式
    goto :error
)

echo.
echo [3/5] 检查编译输出...
if exist "target\classes\templates\landmarks.html" (
    echo ✓ 已编译的 landmarks.html 存在
    findstr /C:"类型" target\classes\templates\landmarks.html >nul
    if %errorlevel% equ 0 (
        echo ✓ 编译后的文件包含中文字段
    ) else (
        echo ⚠ 编译后的文件可能是旧版本
        echo   建议执行：mvn clean compile
    )
) else (
    echo ⚠ 编译输出不存在，需要编译
    echo   建议执行：mvn clean compile
)

echo.
echo [4/5] 检查应用是否运行...
netstat -ano | findstr :8080 >nul
if %errorlevel% equ 0 (
    echo ✓ 端口8080有应用在运行
    echo   ⚠ 如果刚修改了代码，需要重启应用
) else (
    echo ✗ 端口8080没有应用运行
    echo   需要启动：mvn spring-boot:run
)

echo.
echo [5/5] 检查sites文件夹中的图片...
set count=0
for /d %%d in (src\main\resources\static\images\sites\*) do set /a count+=1
echo ✓ sites文件夹中有 %count% 个景点文件夹

echo.
echo ========================================
echo 诊断完成！
echo ========================================
echo.
echo 📋 建议操作步骤：
echo.
echo 1. 如果编译输出是旧版本，执行：
echo    mvn clean compile
echo.
echo 2. 重启应用：
echo    - 停止当前应用（Ctrl+C）
echo    - 运行：mvn spring-boot:run
echo.
echo 3. 清除浏览器缓存：
echo    - 按 Ctrl+Shift+R 强制刷新
echo    - 或使用无痕模式测试
echo.
echo 4. 访问测试页面：
echo    http://localhost:8080/travel/test-image-mapping
echo.
echo 5. 访问地标页面：
echo    http://localhost:8080/travel/landmarks
echo.
pause
goto :end

:error
echo.
echo ========================================
echo ❌ 发现错误！请检查上述问题
echo ========================================
pause

:end

