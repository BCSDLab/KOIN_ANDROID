#!/usr/bin/env bash
set +x
set -euo pipefail

finish() {
  local code
  case "$1" in
    rocky|github) code=0 ;;
    failed|cancelled) code=1 ;;
    *) exit 1 ;;
  esac
  printf 'route=%s\n' "$1" >> "$GITHUB_OUTPUT"
  exit "$code"
}

fallback() {
  printf '::warning::%s Using GitHub-hosted Maestro.\n' "$1" >&2
  finish github
}

if [[ ! ${SOURCE_SHA:-} =~ ^[0-9a-f]{40}$ ]]; then
  echo '::error::Rocky requires the exact 40-character lowercase Git SHA.' >&2
  finish failed
fi
if [[ ! ${MAESTRO_API_KEY:-} =~ ^[^[:space:]]+$ ]]; then
  fallback 'The Rocky source API key is unavailable.'
fi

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

budget_left() {
  jq -er --argjson now "$(date +%s.%N)" '
    def timestamp: numbers | select(. > 0 and . <= $now + 1);
    .job as $job
    | ($job.created_at | timestamp) as $created
    | ($created + 300) as $approval_deadline
    | if $job.status | IN("pending_approval", "queued") then
        [($approval_deadline - $now | ceil), "approval/queue"]
      else
        ($job.started_at | timestamp | select(. >= $created)) as $started
        | if $started > $approval_deadline then [0, "approval/queue"]
          elif $job.status == "passed" then
            ($job.finished_at | timestamp | select(. >= $started)) as $finished
            | [if $finished <= $started + 665 then 1 else 0 end, "active"]
          else [($started + 665 - $now | ceil), "active"] end
      end | @tsv
  ' 2>/dev/null <<< "$reply"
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

terminal_result() {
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
  case "$status" in
    passed)
      if ! jq -e '.job.summary | .tests == 23 and .skipped == 0 and .failures == 0 and .errors == 0' \
        >/dev/null 2>&1 <<< "$reply"; then
        fallback 'Rocky did not report all 23 Maestro tests passed without skips.'
      fi
      local timing remaining budget
      timing=$(budget_left) || fallback 'Rocky returned invalid execution timestamps.'
      IFS=$'\t' read -r remaining budget <<< "$timing"
      (( remaining > 0 )) || fallback "Rocky exceeded the $budget budget."
      finish rocky
      ;;
    failed)
      if jq -e '.job.summary.failures | numbers | . > 0' >/dev/null 2>&1 <<< "$reply"; then
        echo '::error::Maestro test assertions failed on Rocky.' >&2
        finish failed
      fi
      fallback 'Rocky reported an incomplete or infrastructure-failed suite.'
      ;;
    error)
      fallback 'Rocky could not complete the build or suite.'
      ;;
  esac
}

cancel_timed_out_job() {
  # The project API leaves terminal jobs unchanged, so a result racing this request is still visible.
  if reply=$(api POST "/api/jobs/$job/cancel" --header 'Content-Type: application/json' --data-binary '{}') \
    && read_job; then
    log_phase
    case "$status/$stage" in
      passed/*|failed/*|error/*) terminal_result ;;
      cancelled/*|running/cancelling) printf 'Requested cancellation of timed-out Rocky job %s.\n' "$job" ;;
      *) echo '::warning::Rocky did not confirm timeout cancellation.' >&2 ;;
    esac
  else
    echo '::warning::Could not confirm cancellation of the timed-out Rocky job.' >&2
  fi
  fallback "Rocky exceeded the $budget budget."
}

body=$(jq -cn --arg sha "$SOURCE_SHA" '{$sha}')
job=
# Never retry an ambiguous POST: it may have registered a build on Rocky.
reply=$(api POST /api/projects/koin/builds --header 'Content-Type: application/json' --data-binary "$body") \
  || fallback 'Rocky source build submission was unavailable.'
read_job || fallback 'Rocky did not confirm the requested source build.'
printf 'Rocky job %s for %s registered. Approve this build at https://maestro.ethansup.net/.\n' "$job" "$SOURCE_SHA"

registered_at=$SECONDS
last_phase=
last_phase_at=$registered_at
while :; do
  log_phase
  case "$status/$stage" in
    cancelled/*|running/cancelling)
      echo '::error::Rocky job was cancelled outside this timeout policy.' >&2
      finish cancelled
      ;;
    passed/*|failed/*|error/*) terminal_result ;;
  esac
  case "$status" in
    pending_approval) interval=60 ;;
    queued|running) interval=30 ;;
  esac
  timing=$(budget_left) || fallback 'Rocky returned invalid execution timestamps.'
  IFS=$'\t' read -r remaining budget <<< "$timing"
  (( remaining > 0 )) || cancel_timed_out_job
  sleep "$((remaining < interval ? remaining : interval))"
  reply=$(api GET "/api/jobs/$job") || fallback 'Rocky job status was unavailable.'
  read_job || fallback 'Rocky returned an invalid status for this source build.'
done
