#!/usr/bin/env bash
set -euo pipefail
# SDK/Gradle が無い環境でも、実際の純Kotlinコアをコンパイルして検証する。
cd "$(dirname "$0")/.."
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
kotlinc core/island/src/main/kotlin/jp/keiphoto/hyperisland/core/IslandCoordinator.kt core/island/src/main/kotlin/jp/keiphoto/hyperisland/core/NativeConflictGuard.kt scripts/CoreSmoke.kt -include-runtime -d "$TMP/core-smoke.jar"
java -jar "$TMP/core-smoke.jar"
