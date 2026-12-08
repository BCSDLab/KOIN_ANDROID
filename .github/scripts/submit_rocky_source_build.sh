#!/usr/bin/env bash
# Build the exact commit on Rocky and run all 23 Maestro flows there. No GitHub-hosted fallback.
set +x
set -euo pipefail

DEADLINE_SECONDS=$((170 * 60))
MAX_POLL_FAILURES=10

fail() {
  printf '::error::%s\n' "$1" >&2
  exit 1
}

[[ ${SOURCE_SHA:-} =~ ^[0-9a-f]{40}$ ]] || fail 'Rocky requires the exact 40-character lowercase Git SHA.'
[[ ${MAESTRO_API_KEY:-} =~ ^[^[:space:]]+$ ]] || fail 'KOIN_ROCKY_MAESTRO_API_KEY is unavailable.'

api() {
  local method=$1 route=$2
  shift 2
  # Read the Bearer header on stdin; do not put it in curl's argument list.
  curl -q --silent --fail --proto '=https' --max-time 30 \
    --request "$method" --header @- "$@" \
    "https://maestro.ethansup.net$route" <<< "Authorization: Bearer $MAESTRO_API_KEY"
}

read_job() {
  local fields
  fields=$(jq -er --arg sha "$SOURCE_SHA" --arg id "$job" '
    .job | select(.source_sha == $sha and ($id == "" or .id == $id))
    | select(.id | strings | test("\\A[0-9a-f]{32}\\z"))
    | select(.status | IN("pending_approval", "queued", "running", "passed", "failed", "error", "cancelled"))
    | [.id, .status, (.stage | if IN("preparing", "building", "booting", "running", "collecting", "cancelling")
                            then . else "" end)] | @tsv
  ' 2>/dev/null <<< "$reply") || return 1
  IFS=$'\t' read -r job status stage <<< "$fields"
}

log_phase() {
  local phase=$status now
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
}

finish() {
  jq -r '
    def bounded($max): numbers | select(. >= 0 and . <= $max and . == floor);
    .job.summary // {} |
    (.gradle_seconds | bounded(5400) | "Gradle build: \(.) s"),
    (.suite_seconds | bounded(21600) | "Maestro suite: \(.) s"),
    (.tests | bounded(23) | "Maestro tests: \(.)"),
    (.failures | bounded(23) | "Maestro failures: \(.)"),
    (.errors | bounded(23) | "Maestro errors: \(.)"),
    (.skipped | bounded(23) | "Maestro skipped: \(.)")
  ' 2>/dev/null <<< "$reply" || true
  printf 'Rocky result: https://maestro.ethansup.net/\n'
  case "$status" in
    passed)
      jq -e '.job.summary | .tests == 23 and .skipped == 0 and .failures == 0 and .errors == 0' \
        >/dev/null 2>&1 <<< "$reply" || fail 'Rocky did not report all 23 Maestro tests passed without skips.'
      exit 0
      ;;
    failed)
      if jq -e '.job.summary.failures | numbers | . > 0' >/dev/null 2>&1 <<< "$reply"; then
        fail 'Maestro test assertions failed on Rocky.'
      fi
      fail 'Rocky reported an incomplete or infrastructure-failed suite.'
      ;;
    error) fail 'Rocky could not complete the build or suite.' ;;
    cancelled) fail 'Rocky job was cancelled.' ;;
    *) fail 'Rocky returned an unexpected terminal status.' ;;
  esac
}

body=$(jq -cn --arg sha "$SOURCE_SHA" '{$sha}')
job=
# Never retry an ambiguous POST: it may have registered a build on Rocky.
reply=$(api POST /api/projects/koin/builds --header 'Content-Type: application/json' --data-binary "$body") \
  || fail 'Rocky source build submission was unavailable.'
read_job || fail 'Rocky did not confirm the requested source build.'
printf 'Rocky job %s registered for %s.\n' "$job" "$SOURCE_SHA"

registered_at=$SECONDS
last_phase=
last_phase_at=$registered_at
poll_failures=0
while :; do
  log_phase
  case "$status/$stage" in
    running/cancelling) status=cancelled; finish ;;
    passed/*|failed/*|error/*|cancelled/*) finish ;;
    *) ;; # still queued or running
  esac
  if (( SECONDS - registered_at >= DEADLINE_SECONDS )); then
    api POST "/api/jobs/$job/cancel" --header 'Content-Type: application/json' --data-binary '{}' >/dev/null || true
    fail "Rocky did not finish within $((DEADLINE_SECONDS / 60)) minutes; cancellation requested."
  fi
  sleep 30
  # Tolerate brief controller restarts; the job itself survives on Rocky.
  if reply=$(api GET "/api/jobs/$job") && read_job; then
    poll_failures=0
  else
    poll_failures=$((poll_failures + 1))
    (( poll_failures < MAX_POLL_FAILURES )) || fail 'Rocky job status stayed unavailable.'
  fi
done
