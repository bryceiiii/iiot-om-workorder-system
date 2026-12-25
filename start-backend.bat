@echo off
chcp 65001 >nul
set "JAVA_HOME=D:\IDEA\IntelliJ IDEA 2026.2.3\jbr"
set "PATH=%JAVA_HOME%\bin;%PATH%"
cd /d "%~dp0backend"
if not exist "data" mkdir data

echo ==================================================
echo  正在启动工业设备智能运维与工单管理系统后端 (8080)
echo  Swagger 文档: http://localhost:8080/swagger-ui.html
echo ==================================================

if exist "target\iiot-om-backend-1.0.0.jar" (
    "%JAVA_HOME%\bin\java.exe" -jar target\iiot-om-backend-1.0.0.jar
) else (
    call "%~dp0.tools\apache-maven-3.9.9\bin\mvn.cmd" -s "%~dp0.tools\aliyun-settings.xml" -o spring-boot:run
)
pause
