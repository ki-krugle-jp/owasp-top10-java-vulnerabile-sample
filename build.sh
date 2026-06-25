#!/usr/bin/env bash
set -euo pipefail
rm -rf build
mkdir -p build/classes
find src/main/java -name "*.java" > build/sources.txt
javac -encoding UTF-8 -d build/classes @build/sources.txt
jar --create --file build/owasp-demo.jar -C build/classes .
echo "Build completed: build/owasp-demo.jar"
