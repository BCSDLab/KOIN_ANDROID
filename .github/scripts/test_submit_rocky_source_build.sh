#!/usr/bin/env bash
set -euo pipefail

script=$(cd -- "$(dirname -- "$0")" && pwd)/submit_rocky_source_build.sh
scratch=$(mktemp -d)
trap 'rm -rf "$scratch"' EXIT
export SOURCE_SHA=0123456789abcdef0123456789abcdef01234567
export MAESTRO_API_KEY=rocky-test-token
export GITHUB_OUTPUT="$scratch/output"
export CALLS="$scratch/calls"
export JOB_ID=0123456789abcdef0123456789abcdef

cat > "$scratch/mock-env" <<'MOCK'
mock_now=1000
SECONDS=0

date() {
  [[ $* == '+%s.%N' ]] || return 98
  printf '%s.25\n' "$mock_now"
}

sleep() {
  mock_now=$((mock_now + $1))
  SECONDS=$((SECONDS + $1))
}

curl() {
  local auth method url body= status=pending_approval stage=pending_approval
  local started=null finished=null summary=null
  read -r auth
  [[ $auth == "Authorization: Bearer $MAESTRO_API_KEY" && $* != *"$MAESTRO_API_KEY"* ]] || return 98
  [[ ${!#} == https://maestro.ethansup.net/* ]] || return 98
  url=${!#}
  while (( $# > 1 )); do
    case "$1" in
      --request) method=$2; shift ;;
      --data-binary) body=$2; shift ;;
    esac
    shift
  done
  printf '%s %s %s\n' "$mock_now" "$method" "${url#https://maestro.ethansup.net}" >> "$CALLS"
  case "$method ${url#https://maestro.ethansup.net}" in
    'POST /api/projects/koin/builds')
      [[ $body == '{"sha":"'"$SOURCE_SHA"'"}' ]] || return 98
      [[ $SCENARIO != submit_unavailable ]] || return 22
      ;;
    "GET /api/jobs/$JOB_ID")
      case "$SCENARIO" in
        approval_timeout) ;;
        queue_timeout) status=queued; stage=queued ;;
        active_timeout|racing_failure|invalid_start)
          status=running; stage=building; started=1015.25
          if [[ $SCENARIO == invalid_start ]]; then started='"1015.25"'; fi
          ;;
        cancelled) status=cancelled; stage=cancelled ;;
        cancelling) status=running; stage=cancelling; started=1015.25 ;;
        poll_unavailable) return 22 ;;
        pass|partial|failed|infra_suite|infra_build|late_pass)
          local tests=23 failures=0 errors=0
          status=passed; started=1015.25; finished=1059.25
          case "$SCENARIO" in
            partial) tests=22 ;;
            failed) status=failed; failures=1; errors=1 ;;
            infra_suite) status=failed; errors=1 ;;
            infra_build) status=error ;;
            late_pass)
              finished=1681.25
              # The final GET sees a completion one second after the active deadline.
              if (( mock_now < 1680 )); then
                status=running; stage=building; finished=null
              fi
              ;;
          esac
          summary="{\"tests\":$tests,\"failures\":$failures,\"errors\":$errors,\"skipped\":0}"
          ;;
        *) return 98 ;;
      esac
      ;;
    "POST /api/jobs/$JOB_ID/cancel")
      [[ $body == '{}' ]] || return 98
      case "$SCENARIO" in
        approval_timeout|queue_timeout) status=cancelled; stage=cancelled ;;
        active_timeout) status=running; stage=cancelling; started=1015.25 ;;
        racing_failure)
          status=failed; stage=failed; started=1015.25; finished=1680.25
          summary='{"tests":23,"failures":1,"errors":0,"skipped":0}'
          ;;
        *) return 98 ;;
      esac
      ;;
    *) return 98 ;;
  esac
  printf '{"job":{"id":"%s","source_sha":"%s","status":"%s","stage":"%s","created_at":1000.25,"started_at":%s,"finished_at":%s,"summary":%s,"error":"raw fixture message"}}\n' \
    "$JOB_ID" "$SOURCE_SHA" "$status" "$stage" "$started" "$finished" "$summary"
}
MOCK

run_case() {
  local scenario=$1 route=$2 expected_code=$3 expected_cancel=${4:-none} code=0 time method path cancel=none submits=0
  : > "$GITHUB_OUTPUT"
  : > "$CALLS"
  SCENARIO=$scenario BASH_ENV="$scratch/mock-env" "$BASH" "$script" > "$scratch/log" 2>&1 || code=$?
  while read -r time method path; do
    case "$method $path" in
      'POST /api/projects/koin/builds') submits=$((submits + 1)) ;;
      "POST /api/jobs/$JOB_ID/cancel")
        if [[ $cancel == none ]]; then cancel=$time; else cancel=duplicate; fi
        ;;
    esac
  done < "$CALLS"
  if [[ $code != "$expected_code" || $(< "$GITHUB_OUTPUT") != "route=$route" || $submits != 1 || $cancel != "$expected_cancel" ]] \
    || grep -Eq 'rocky-test-token|raw fixture message' "$scratch/log"; then
    printf 'Failed %s (exit=%s, output=%s, submits=%s, cancel=%s)\n' \
      "$scenario" "$code" "$(< "$GITHUB_OUTPUT")" "$submits" "$cancel" >&2
    cat "$scratch/log" "$CALLS" >&2
    return 1
  fi
  printf 'Passed %s\n' "$scenario"
}

run_case pass rocky 0
run_case partial github 0
run_case failed failed 1
run_case infra_suite github 0
run_case infra_build github 0
run_case submit_unavailable github 0
run_case poll_unavailable github 0
run_case approval_timeout github 0 1300
run_case queue_timeout github 0 1300
run_case active_timeout github 0 1680
run_case racing_failure failed 1 1680
run_case late_pass github 0
run_case invalid_start github 0
run_case cancelled cancelled 1
run_case cancelling cancelled 1
