@echo off
rem SmartCafe Kiosk run (Windows) - requires Java 11+
chcp 65001 > nul
cd /d "%~dp0"
where java > nul 2>&1
if errorlevel 1 (
  echo [ERROR] java not found. Install Java 11+ ^(e.g. https://adoptium.net^) and add it to PATH.
  pause
  exit /b 1
)
if not exist SmartCafeKiosk.jar call build.bat
if not exist SmartCafeKiosk.jar exit /b 1
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstdin.encoding=UTF-8 -jar SmartCafeKiosk.jar
pause
