@echo off
setlocal
cd /d "%~dp0"
where java >nul 2>&1
if errorlevel 1 (
  echo Java 21 or newer is required.
  pause
  exit /b 1
)
echo NIET: http://127.0.0.1:8080
java -jar "run\NIET.jar" --spring.profiles.active=local %*
if errorlevel 1 pause
