@echo off
setlocal
set DIR=%~dp0
if not exist "%DIR%gradle\wrapper" mkdir "%DIR%gradle\wrapper"
echo Downloading official Gradle 8.11.1 Wrapper JAR...
powershell -NoProfile -ExecutionPolicy Bypass -Command "Invoke-WebRequest -Uri 'https://raw.githubusercontent.com/gradle/gradle/v8.11.1/gradle/wrapper/gradle-wrapper.jar' -OutFile '%DIR%gradle\wrapper\gradle-wrapper.jar'"
if errorlevel 1 (
  echo Download failed. Check your internet connection or firewall.
  exit /b 1
)
echo Wrapper setup complete. Reopen Android Studio and sync the project.
pause
