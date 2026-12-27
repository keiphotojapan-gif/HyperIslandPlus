#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
check() {
  local expected="$1" path="$2"
  local actual
  actual="$(git hash-object "$path")"
  if [ "$actual" != "$expected" ]; then
    printf 'Frozen M0 core modified: %s\n' "$path" >&2
    exit 1
  fi
  printf 'PASS frozen %s\n' "$path"
}
check fa69085ce152fe9bd2dd65d44374c4d39ac639ad app/src/main/java/jp/keiphoto/hyperisland/platform/IslandListener.kt
check ff4e2742d225029c3e33f12f1fbef8dc03552fc2 core/island/src/main/kotlin/jp/keiphoto/hyperisland/core/IslandCoordinator.kt
check ab82305f8670128c8a9c9f32ae6ad4791c62b355 app/src/main/java/jp/keiphoto/hyperisland/platform/CapabilityReader.kt
