#!/usr/bin/env sh
set -e
cd "$(dirname "$0")"
rm -rf out/test && mkdir -p out/test
javac --release 11 -encoding UTF-8 -d out/test $(find src test -name '*.java')
java -Dstdout.encoding=UTF-8 -cp out/test com.smartcafe.SmartCafeTests
