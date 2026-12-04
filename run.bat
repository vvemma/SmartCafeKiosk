@echo off
chcp 65001 > nul
if not exist SmartCafeKiosk.jar call build.bat
java -Dstdout.encoding=UTF-8 -Dstdin.encoding=UTF-8 -jar SmartCafeKiosk.jar
