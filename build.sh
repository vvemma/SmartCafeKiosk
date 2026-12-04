#!/usr/bin/env sh
# SmartCafe Kiosk 빌드: out/ 에 컴파일 후 실행 가능한 SmartCafeKiosk.jar 생성
set -e
cd "$(dirname "$0")"
rm -rf out && mkdir -p out/classes
javac --release 17 -encoding UTF-8 -d out/classes $(find src -name '*.java')
jar --create --file SmartCafeKiosk.jar --main-class com.smartcafe.Main -C out/classes .
echo "Build complete: SmartCafeKiosk.jar"
