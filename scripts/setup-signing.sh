#!/usr/bin/env bash
# Owner-run setup only. Never rotate or overwrite an existing remote signing identity.
set -euo pipefail
umask 077
repo="keiphotojapan-gif/HyperIslandPlus"
dir="${HYPER_KEY_DIR:-$HOME/.hyperisland-signing}"
key="$dir/hyperisland.p12"
passfile="$dir/password"
for tool in gh keytool openssl base64; do command -v "$tool" >/dev/null || { echo "Missing command: $tool" >&2; exit 1; }; done
gh auth status

# Fail before creating keys if remote signing state cannot be read.
auth_help() {
  echo "Cannot read Actions signing configuration. No signing material has been changed." >&2
  echo "If Codespaces reports HTTP 403 with its default token, use a separately authorized CLI login on a trusted terminal:" >&2
  echo '  env -u GH_TOKEN -u GITHUB_TOKEN gh auth login --hostname github.com --web --git-protocol https' >&2
  echo '  env -u GH_TOKEN -u GITHUB_TOKEN bash scripts/setup-signing.sh' >&2
}
if ! secrets="$(gh secret list --repo "$repo" --app actions --json name --jq '.[].name')"; then auth_help; exit 1; fi
if ! remote_cert="$(gh variable list --repo "$repo" --json name,value --jq '.[] | select(.name=="HYPER_SIGNING_CERT_SHA256") | .value')"; then auth_help; exit 1; fi
has_secret() { grep -Fxq "$1" <<< "$secrets"; }
remote_key=false; remote_pass=false
if has_secret HYPER_SIGNING_KEYSTORE; then remote_key=true; fi
if has_secret HYPER_SIGNING_PASSWORD; then remote_pass=true; fi
normalize() { tr '[:upper:]' '[:lower:]' | tr -d '[:space:]:'; }
remote_cert="$(printf '%s' "$remote_cert" | normalize)"
if [ -n "$remote_cert" ] && ! [[ "$remote_cert" =~ ^[0-9a-f]{64}$ ]]; then
  echo "Remote certificate pin has an unexpected format. Stop and inspect Settings." >&2; exit 1
fi

if [ -z "$remote_cert" ] && { $remote_key || $remote_pass; }; then
  echo "Unpinned remote signing secrets exist. Refusing to replace or adopt them automatically." >&2
  echo "Recover the original signing material and review repository settings before proceeding." >&2
  exit 1
fi
if [ -n "$remote_cert" ] && $remote_key && $remote_pass; then
  echo "Remote signing is already configured. No credentials were changed."
  echo "Pinned public certificate: $remote_cert"
  echo "Use the existing signed build or rerun the latest push workflow."
  exit 0
fi
if [ -e "$key" ] || [ -e "$passfile" ]; then
  if [ ! -f "$key" ] || [ ! -f "$passfile" ]; then
    echo "Incomplete local backup; recover both original files. No new key will be generated." >&2; exit 1
  fi
  echo "Existing local signing material detected. It will not be regenerated."
else
  if [ -n "$remote_cert" ]; then
    echo "A remote certificate is pinned. Restore its original key and password locally; do not generate another key." >&2; exit 1
  fi
  mkdir -p "$dir"
  chmod 700 "$dir"
  printf '%s\n' "This creates a permanent signing identity. Back up the key and password securely."
  read -r -p "Type CREATE to proceed: " answer
  [ "$answer" = CREATE ] || exit 1
  openssl rand -hex 32 > "$passfile"
  export HYPER_KEY_PASSWORD="$(cat "$passfile")"
  trap 'unset HYPER_KEY_PASSWORD' EXIT
  keytool -genkeypair -storetype PKCS12 -keystore "$key" -storepass:env HYPER_KEY_PASSWORD -keypass:env HYPER_KEY_PASSWORD -alias hyperisland -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Hyper Island Plus Development"
fi
export HYPER_KEY_PASSWORD="$(cat "$passfile")"
trap 'unset HYPER_KEY_PASSWORD' EXIT
cert="$(keytool -exportcert -keystore "$key" -storepass:env HYPER_KEY_PASSWORD -alias hyperisland | openssl dgst -sha256 -r | awk '{print $1}' | normalize)"
[[ "$cert" =~ ^[0-9a-f]{64}$ ]]
if [ -n "$remote_cert" ] && [ "$remote_cert" != "$cert" ]; then
  echo "Local certificate does not match the pinned remote identity. No credentials were changed." >&2; exit 1
fi
# Pin the certificate first so an interrupted registration can be resumed with the same key.
if [ -z "$remote_cert" ]; then gh variable set HYPER_SIGNING_CERT_SHA256 --repo "$repo" --body "$cert"; fi
if ! $remote_key; then base64 < "$key" | tr -d '\n' | gh secret set HYPER_SIGNING_KEYSTORE --repo "$repo" --app actions; fi
if ! $remote_pass; then gh secret set HYPER_SIGNING_PASSWORD --repo "$repo" --app actions < "$passfile"; fi
# Verify remote configuration names and the public pin after registration.
# Never print either secret value or ask the owner to disclose it.
registered="$(gh secret list --repo "$repo" --app actions --json name --jq '.[].name')"
for name in HYPER_SIGNING_KEYSTORE HYPER_SIGNING_PASSWORD; do
  if ! grep -Fxq "$name" <<< "$registered"; then
    echo "Missing remote Actions secret: $name; retain the original local key and retry." >&2
    exit 1
  fi
done
registered_cert="$(gh variable list --repo "$repo" --json name,value --jq '.[] | select(.name=="HYPER_SIGNING_CERT_SHA256") | .value' | normalize)"
if [ "$registered_cert" != "$cert" ]; then
  echo "Remote public certificate pin could not be confirmed. Do not regenerate the key." >&2
  exit 1
fi
echo "Signing settings registered. Public certificate SHA256: $cert"
echo "Back up $dir outside ephemeral Codespaces. Never commit or share the key/password."
echo "Re-run the latest push build or run the Android M1 verification workflow on develop/m0."
