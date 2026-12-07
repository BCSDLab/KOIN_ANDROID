#!/usr/bin/env bash
# Run on the KOIN Rocky runner with the encrypted GitHub Actions artifact.
set -euo pipefail
umask 077

if [[ $# != 3 || ! "$2" =~ ^[0-9a-f]{40}$ ]]; then
  echo "Usage: bash $0 <koin-maestro.tar.gpg> <expected-commit-sha> <new-results-dir>" >&2
  exit 2
fi
bundle=$1
expected_sha=$2
output=$3
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT

# Decrypt fully before consuming anything. Extract only the expected regular
# file contents to fixed destinations, never paths supplied by the archive.
gpg --batch --homedir "$HOME/.local/share/koin-qa-artifact-key" --decrypt -- "$bundle" > "$work/bundle.tar"
tar -xOf "$work/bundle.tar" -- build-sha.txt > "$work/build-sha.txt"
if ! printf '%s\n' "$expected_sha" | cmp -s - "$work/build-sha.txt"; then
  echo 'QA bundle revision does not match the requested commit.' >&2
  exit 1
fi
for file in app.apk flows.zip; do
  tar -xOf "$work/bundle.tar" -- "$file" > "$work/$file"
  test -s "$work/$file"
done

mkdir -p -- "$(dirname -- "$output")"
mkdir -- "$output"
printf '%s\n' "$expected_sha" > "$output/build-sha.txt"
printf 'Built Git revision: %s\n' "$expected_sha"
MAESTRO_API_KEY=$(< "$HOME/.local/share/maestro-actions/token-koin") MAESTRO_ENV_JSON='{}' \
  python3 "$HOME/maestro-actions/maestro-actions/client.py" \
    --url http://127.0.0.1:8769 --project koin --app-file "$work/app.apk" \
    --flows "$work/flows.zip" --output "$output" --timeout 6900 |
  tee "$work/client.log"
if ! sed -n 's/^Summary: //p' "$work/client.log" |
    jq -es 'length == 1 and (.[0] | .tests == 23 and .skipped == 0)' >/dev/null; then
  echo 'Rocky did not report all 23 Maestro tests completed without skips.' >&2
  exit 1
fi
