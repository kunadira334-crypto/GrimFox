#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
exec ./gradlew :manager:assembleRelease --no-daemon --console=plain -I gradle/low-memory.gradle "$@"
