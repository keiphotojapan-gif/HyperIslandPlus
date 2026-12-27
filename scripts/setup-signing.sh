#!/usr/bin/env bash
# Run locally or in a trusted terminal with Java and authenticated gh CLI.
set -euo pipefail
umask 077
repo="keiphotojapan-gif/HyperIslandPlus"
dir="${HYPER_KEY_DIR:-$HOME/.hyperisland-signing}"
mkdir -p "$dir"
chmod 700 "$dir"
key="$dir/hyperisland.p12"
passfile="$dir/password"
if [ -e "$key" ] || [ -e "$passfile" ]; then
  echo "Existing signing material detected. Refusing to overwrite or rotate it."
  exit 1
fi
gh auth status
printf '%s\n' "This creates a permanent signing identity. Back up both files securely."
read -r -p "Type CREATE to proceed: " answer
[ "$answer" = CREATE ] || exit 1
openssl rand -hex 32 > "$passfile"
export HYPER_KEY_PASSWORD="$(cat "$passfile")"
keytool -genkeypair -storetype PKCS12 -keystore "$key" -storepass:env HYPER_KEY_PASSWORD -keypass:env HYPER_KEY_PASSWORD -alias hyperisland -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Hyper Island Plus Development"
cert="$(keytool -exportcert -keystore "$key" -storepass:env HYPER_KEY_PASSWORD -alias hyperisland | openssl dgst -sha256 -r | awk '{print $1}')"
base64 -w0 "$key" | gh secret set HYPER_SIGNING_KEYSTORE --repo "$repo"
gh secret set HYPER_SIGNING_PASSWORD --repo "$repo" < "$passfile"
gh variable set HYPER_SIGNING_CERT_SHA256 --repo "$repo" --body "$cert"
unset HYPER_KEY_PASSWORD
echo "Certificate SHA256: $cert"
echo "Back up $dir outside ephemeral Codespaces. Never commit or share the key/password."
