#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
check() {
  local expected="$1" path="$2"
  local actual
  actual="$(git hash-object "$path")"
  test "$actual" = "$expected" || { printf 'Design dependency changed: %s\n' "$path" >&2; exit 1; }
  printf 'PASS design asset %s\n' "$path"
}
check de34bfee6f026a6ffeb810715120837dedadf425 app/src/main/java/io/github/neoruaa/glasmio/core/GlassTokens.kt
check 2399d724438fd0c8b66b4625b61b89ddba8d4b23 app/src/main/java/io/github/neoruaa/glasmio/core/GlasmioTypography.kt
check 047c92f6e2212473dc436020afed689527076d44 app/src/main/res/font/inter_variable.ttf
check 21f6aff961064c2e429f570995e446bcdd555422 app/src/main/assets/licenses/Inter-OFL.txt
