@echo off
chcp 65001 >nul
cd /d "%~dp0frontend"
echo ==================================================
echo  正在启动 Vue 3 前端演示端 (http://localhost:5173)
echo ==================================================
npm run dev
pause
