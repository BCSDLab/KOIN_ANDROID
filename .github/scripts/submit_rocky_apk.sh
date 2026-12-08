#!/usr/bin/env bash
# Submit the current Actions build without publishing a copy of the Rocky client.
set +x
set -euo pipefail
shopt -s inherit_errexit
umask 077

if [[ ! ${MAESTRO_API_KEY:-} =~ ^[^[:space:]]+$ ]]; then
  echo '::error::Set KOIN_ROCKY_MAESTRO_API_KEY for direct submission. The encrypted bundle is available for the existing SSH handoff.'
  exit 1
fi

bundle="${RUNNER_TEMP:?}/koin-maestro"
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT

api() {
  local method=$1 route=$2
  shift 2
  # Read the Bearer header on stdin; do not put it in curl's argument list.
  curl -q --silent --show-error --fail --proto '=https' --max-time 60 \
    --request "$method" --header @- "$@" \
    "https://maestro.ethansup.net$route" <<< "Authorization: Bearer $MAESTRO_API_KEY"
}

api_json() {
  local method=$1 route=$2 body=$3
  api "$method" "$route" --header 'Content-Type: application/json' --data-binary "$body"
}

upload() {
  local kind=$1 file=$2 size limit=$3 reply id route chunk offset count next
  size=$(stat -c %s -- "$file")
  if (( size < 1 || size > limit )); then
    printf 'Invalid %s size: %s bytes\n' "$kind" "$size" >&2
    return 1
  fi

  reply=$(api_json POST /api/uploads "$(jq -cn --arg kind "$kind" --arg filename "${file##*/}" \
    --argjson size "$size" '{project:"koin", $kind, $filename, $size}')")
  id=$(jq -er '.id | strings | select(test("^[0-9a-f]{32}$"))' <<< "$reply")
  route="/api/uploads/$id"
  chunk=$(jq -er '.chunk_size | select(type == "number" and floor == . and . > 0) | [., 8388608] | min' <<< "$reply")
  offset=$(jq -er --argjson size "$size" '.offset | select(type == "number" and floor == . and . >= 0 and . <= $size)' <<< "$reply")
  while (( offset < size )); do
    count=$(( size - offset < chunk ? size - offset : chunk ))
    next=$(( offset + count ))
    dd if="$file" of="$work/chunk" bs=8M iflag=skip_bytes,count_bytes skip="$offset" count="$count" status=none
    reply=$(api PUT "$route" --header 'Content-Type: application/octet-stream' \
      --header "Upload-Offset: $offset" --data-binary "@$work/chunk")
    jq -e --argjson next "$next" '.offset == $next' <<< "$reply" >/dev/null || {
      echo 'Rocky upload offset mismatch; job was not submitted.' >&2
      return 1
    }
    offset=$next
  done
  api_json POST "$route/complete" '{}' >/dev/null
  printf '%s\n' "$id"
}

apk=$(upload apk "$bundle/app.apk" "$((512 * 1024 * 1024))")
flows=$(upload flows "$bundle/flows.zip" "$((20 * 1024 * 1024))")
body=$(jq -cn --arg apk "$apk" --arg flows "$flows" \
  '{project:"koin", apk_upload:$apk, flows_upload:$flows, env:{}}')
# Never retry an ambiguous POST: it may have created a job on Rocky.
reply=$(api_json POST /api/jobs "$body")
job=$(jq -er '.job.id | strings | select(test("^[0-9a-f]{32}$"))' <<< "$reply")
printf 'Rocky job submitted: %s\n' "$job"

deadline=$((SECONDS + 6900)) # Allow queue time as well as Rocky's 90-minute execution cap.
while (( SECONDS < deadline )); do
  reply=$(api GET "/api/jobs/$job")
  status=$(jq -er '.job.status' <<< "$reply")
  if [[ $status != "${last_status:-}" ]]; then
    printf 'Rocky job %s: %s (+%ss)\n' "$job" "$status" "$SECONDS"
    last_status=$status
  fi
  case "$status" in
    passed|failed|error|cancelled)
      jq -c '.job | {status, summary}' <<< "$reply"
      if [[ $status != passed ]]; then
        exit 1
      fi
      if ! jq -e '.job.summary | .tests == 23 and .skipped == 0' <<< "$reply" >/dev/null; then
        echo '::error::Rocky did not report all 23 Maestro tests completed without skips.' >&2
        exit 1
      fi
      exit 0
      ;;
    queued|preparing|booting|running|collecting) sleep 15 ;;
    *) echo 'Unexpected Rocky job status.' >&2; exit 1 ;;
  esac
done
printf 'Timed out waiting for Rocky job %s; check the dashboard before resubmitting.\n' "$job" >&2
exit 1
