#!/usr/bin/env sh
cd "$(dirname "$0")"
[ -f SmartCafeKiosk.jar ] || ./build.sh
exec java -Dstdout.encoding=UTF-8 -jar SmartCafeKiosk.jar
