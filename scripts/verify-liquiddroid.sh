#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
check() {
  local expected="$1" path="$2"
  local actual
  actual="$(git hash-object "$path")"
  if [ "$actual" != "$expected" ]; then
    printf 'Pinned LiquidDroid source modified: %s\n' "$path" >&2
    exit 1
  fi
  printf 'PASS upstream LiquidDroid %s\n' "$path"
}
check 863c60f58da8eb4cc3f34616015e70ca9a2b529f app/src/main/java/dev/liquiddroid/portable/RuneBackdrop.kt
check 24472cf4837f654125698dc67b7debb251bf130b app/src/test/java/dev/liquiddroid/portable/GlassSampleTest.kt
check d645695673349e3947e8e5ae42332d0ac3164cd7 app/src/main/assets/licenses/LiquidDroid-LICENSE.txt
