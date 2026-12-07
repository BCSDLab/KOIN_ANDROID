#!/usr/bin/env bash
set +x
set -euo pipefail

if [[ ! ${MAESTRO_API_KEY:-} =~ ^[^[:space:]]+$ ]]; then
  echo '::error::Set KOIN_ROCKY_MAESTRO_API_KEY before enabling source builds.' >&2
  exit 1
fi
if [[ ! ${SOURCE_SHA:-} =~ ^[0-9a-f]{40}$ ]]; then
  echo '::error::Rocky requires the exact 40-character lowercase Git SHA.' >&2
  exit 1
fi

api() {
  local method=$1 route=$2
  shift 2
  # Read the Bearer header on stdin; do not put it in curl's argument list.
  curl -q --silent --show-error --fail --proto '=https' --max-time 30 \
    --request "$method" --header @- "$@" \
    "https://maestro.ethansup.net$route" <<< "Authorization: Bearer $MAESTRO_API_KEY"
}

job_matches_sha() {
  jq -e --arg sha "$SOURCE_SHA" '.job.source_sha == $sha' >/dev/null <<< "$1" || {
    echo '::error::Rocky did not confirm the requested SHA.' >&2
    return 1
  }
}

body=$(jq -cn --arg sha "$SOURCE_SHA" '{$sha}')
# Never retry an ambiguous POST: it may have registered a build on Rocky.
reply=$(api POST /api/projects/koin/builds --header 'Content-Type: application/json' --data-binary "$body")
job_matches_sha "$reply"
job=$(jq -er '.job.id | strings | select(test("^[0-9a-f]{32}$"))' <<< "$reply")
printf 'Rocky job %s for %s registered. Approve this build at https://maestro.ethansup.net/.\n' "$job" "$SOURCE_SHA"

registered_at=$SECONDS
deadline=$((registered_at + 20700)) # Leave time before the six-hour Actions job limit.
last_phase=
last_phase_at=$registered_at
while (( SECONDS < deadline )); do
  job_matches_sha "$reply"
  status=$(jq -er '.job.status | strings | select(test("^[a-z_]{1,32}$"))' <<< "$reply")
  stage=$(jq -r '.job.stage | strings | select(test("^[a-z_]{1,32}$"))' <<< "$reply")
  phase=$status
  if [[ -n $stage && $stage != "$status" ]]; then phase+="/$stage"; fi
  if [[ $phase != "$last_phase" ]]; then
    now=$SECONDS
    printf 'Rocky job %s: %s (+%ss)' "$job" "$phase" "$((now - registered_at))"
    if [[ -n $last_phase ]]; then
      printf ' [previous phase: %ss]' "$((now - last_phase_at))"
    fi
    printf '\n'
    last_phase=$phase
    last_phase_at=$now
  fi
  case "$status" in
    passed|failed|error|cancelled)
      jq -r '
        def bounded($max): numbers | select(. >= 0 and . <= $max and . == floor);
        .job.summary // {} |
        (.gradle_seconds | bounded(5400) | "Gradle build: \(.) s"),
        (.suite_seconds | bounded(21600) | "Maestro suite: \(.) s"),
        (.tests | bounded(23) | "Maestro tests: \(.)"),
        (.failures | bounded(23) | "Maestro failures: \(.)"),
        (.errors | bounded(23) | "Maestro errors: \(.)"),
        (.skipped | bounded(23) | "Maestro skipped: \(.)")
      ' <<< "$reply"
      if [[ $status != passed ]]; then
        exit 1
      fi
      if ! jq -e '.job.summary | .tests == 23 and .skipped == 0' <<< "$reply" >/dev/null; then
        echo '::error::Rocky did not report all 23 Maestro tests completed without skips.' >&2
        exit 1
      fi
      exit 0
      ;;
    pending_approval) interval=60 ;;
    queued|preparing|building|booting|running|collecting) interval=30 ;;
    *) echo '::error::Unexpected Rocky job status.' >&2; exit 1 ;;
  esac
  remaining=$((deadline - SECONDS))
  (( remaining > 0 )) || break
  sleep "$((remaining < interval ? remaining : interval))"
  (( SECONDS < deadline )) || break
  reply=$(api GET "/api/jobs/$job")
done
printf '::error::Timed out waiting for Rocky job %s. Check the dashboard before resubmitting.\n' "$job" >&2
exit 1
