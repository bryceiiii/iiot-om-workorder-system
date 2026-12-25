@echo off
set "JAVA_HOME=D:\IDEA\IntelliJ IDEA 2026.2.3\jbr"
set "PATH=%JAVA_HOME%\bin;%PATH%"
cd /d "%~dp0backend"
if not exist "data" mkdir data
echo ==================================================
echo  Starting IIoT O^&M Backend (http://localhost:8080)
echo  Swagger UI: http://localhost:8080/swagger-ui.html
echo ==================================================
"%JAVA_HOME%\bin\java.exe" -jar "%~dp0backend\target\iiot-om-backend-1.0.0.jar"
pause
