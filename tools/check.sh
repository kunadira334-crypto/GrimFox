#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
python3 tools/check-branding.py
exec ./gradlew :manager:testDebugUnitTest --no-daemon --console=plain \
  -I gradle/low-memory.gradle -Pgrim.testHeap=1000m \
  '-Dorg.gradle.jvmargs=-Xmx1536m -XX:MaxMetaspaceSize=512m -Dfile.encoding=UTF-8' "$@"
