@echo off
rem SmartCafe Kiosk build (Windows) - requires JDK 11+
chcp 65001 > nul
cd /d "%~dp0"
where javac > nul 2>&1
if errorlevel 1 (
  echo [ERROR] javac not found. Install JDK 11+ and add it to PATH.
  echo         To just run the program, use run.bat with the included SmartCafeKiosk.jar.
  pause
  exit /b 1
)
if exist out rmdir /s /q out
mkdir out\classes
javac --release 11 -encoding UTF-8 -d out\classes -sourcepath src src\com\smartcafe\Main.java
if errorlevel 1 (
  echo [ERROR] Compile failed.
  pause
  exit /b 1
)
jar --create --file SmartCafeKiosk.jar --main-class com.smartcafe.Main -C out\classes .
if errorlevel 1 (
  echo [ERROR] jar creation failed.
  pause
  exit /b 1
)
echo Build complete: SmartCafeKiosk.jar
