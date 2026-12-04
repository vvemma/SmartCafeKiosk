@echo off
rem SmartCafe Kiosk build (Windows)
chcp 65001 > nul
if exist out rmdir /s /q out
mkdir out\classes
dir /s /b src\*.java > out\sources.txt
javac --release 17 -encoding UTF-8 -d out\classes @out\sources.txt || exit /b 1
jar --create --file SmartCafeKiosk.jar --main-class com.smartcafe.Main -C out\classes .
echo Build complete: SmartCafeKiosk.jar
