#!/usr/bin/env bash
set -euo pipefail
# Set up a reproducible local build toolchain; GitHub Actions is the APK source of truth.
SDK="$HOME/android-sdk"
GRADLE_HOME="$HOME/.local/gradle-8.11.1"
mkdir -p "$SDK/cmdline-tools" "$HOME/.local"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
if [ ! -x "$SDK/cmdline-tools/latest/bin/sdkmanager" ]; then
  curl --fail --location --retry 3 https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip -o "$TMP/android.zip"
  unzip -q "$TMP/android.zip" -d "$TMP/android"
  mv "$TMP/android/cmdline-tools" "$SDK/cmdline-tools/latest"
fi
if [ ! -x "$GRADLE_HOME/bin/gradle" ]; then
  curl --fail --location --retry 3 https://services.gradle.org/distributions/gradle-8.11.1-bin.zip -o "$TMP/gradle.zip"
  unzip -q "$TMP/gradle.zip" -d "$HOME/.local"
fi
# Avoid pipefail on yes's SIGPIPE while keeping sdkmanager's actual status.
set +o pipefail
yes | "$SDK/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$SDK" --licenses >/dev/null
set -o pipefail
"$SDK/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$SDK" 'platforms;android-35' 'build-tools;35.0.0' 'platform-tools'
printf 'sdk.dir=%s\n' "$SDK" > local.properties
printf '\nBuild: %s/bin/gradle :core:island:test :app:lintDebug :app:assembleDebug\n' "$GRADLE_HOME"
