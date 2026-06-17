@echo off
chcp 65001 >nul
echo Building Vue frontend (production)...
cd /d "%~dp0frontend"
call npm run build
if errorlevel 1 exit /b 1
echo Copying full dist to backend static (index.html + assets + public: images, models, videos, js)...
xcopy "dist\*" "..\src\main\resources\static\" /E /Y /I
echo Done. 在 IDE 或终端启动后端后打开 http://localhost:8080/travel/
echo.
echo 开发时改完即看：在 frontend 目录执行 npm run dev，访问 http://localhost:5173/travel/
cd /d "%~dp0"
