#!/usr/bin/env bash
set -euo pipefail
umask 077

# Keep these entrypoints aligned with the official Maestro matrix.
flows=(
  article.yaml auth_find_id.yaml auth_find_password.yaml auth_sign_in.yaml auth_sign_up.yaml
  banner.yaml bus.yaml callvan.yaml category.yaml chat.yaml club.yaml department.yaml
  dining.yaml home.yaml land.yaml lost_and_found.yaml notification.yaml operating_info.yaml
  profile.yaml recruitment.yaml settings.yaml store.yaml timetable.yaml
)

apk=$(find koin/build/outputs/apk/qa -type f -name '*.apk' -print -quit)
test -n "$apk"
mkdir -- "${RUNNER_TEMP:?}/koin-maestro"
bundle=$(cd -- "$RUNNER_TEMP/koin-maestro" && pwd)
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT

cp -- "$apk" "$bundle/app.apk"
git rev-parse HEAD > "$bundle/build-sha.txt"
{
  printf 'flows:\n'
  printf '  - %s\n' "${flows[@]}"
} > "$work/config.yaml"
for flow in "${flows[@]}"; do
  cp -- ".maestro/$flow" "$work/"
done
cp -R -- .maestro/common "$work/"
(cd -- "$work" && zip -q -r "$bundle/flows.zip" config.yaml "${flows[@]}" common)
