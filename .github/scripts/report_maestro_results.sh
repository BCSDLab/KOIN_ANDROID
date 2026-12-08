#!/usr/bin/env bash
# Publish the enum-only GitHub Maestro summary. Reporting problems never fail the workflow.
set +x
set -uo pipefail
umask 077
REASONS_DIR=${REASONS_DIR:-maestro-reasons}
TEST_RESULT=${TEST_RESULT:-}

features=(
  article auth_find_id auth_find_password auth_sign_in auth_sign_up banner bus callvan
  category chat club department dining home land lost_and_found notification
  operating_info profile recruitment settings store timetable
)

warn() {
  printf '::warning::Maestro result report skipped: %s\n' "$1"
}

int_or_null() {
  if [[ ${1:-} =~ ^(0|[1-9][0-9]{0,8})$ ]]; then printf '%s' "$1"; else printf 'null'; fi
}

flow_json() {
  local name=$1 file="$REASONS_DIR/$1.json" missing_status=skipped
  if [[ -f $file ]] && jq -ce --arg name "$name" '
      select(
        type == "object" and
        (keys == ["anr_package", "name", "reason", "seconds", "status"]) and
        .name == $name and
        (.status | IN("passed", "failed", "skipped", "cancelled")) and
        (.reason | IN("passed", "assertion", "emulator_anr", "emulator_boot", "infra", "unknown")) and
        (.anr_package == null or (.anr_package | IN(
          "com.google.android.apps.nexuslauncher",
          "com.google.android.apps.messaging",
          "com.android.systemui",
          "in.koreatech.koin.dev"))) and
        (.seconds == null or (.seconds | type == "number" and floor == . and . >= 0))
      ) | {name, status, reason, anr_package, seconds}' "$file" 2>/dev/null; then
    return
  fi
  [[ $TEST_RESULT == cancelled ]] && missing_status=cancelled
  jq -cn --arg name "$name" --arg status "$missing_status" \
    '{name: $name, status: $status, reason: "infra", anr_package: null, seconds: null}'
}

report() {
  if [[ ! ${MAESTRO_API_KEY:-} =~ ^[^[:space:]]+$ ]]; then
    warn 'KOIN_ROCKY_MAESTRO_API_KEY is not set.'
    return 0
  fi
  if [[ ! ${RUN_ID:-} =~ ^[1-9][0-9]*$ || ! ${RUN_ATTEMPT:-} =~ ^[1-9][0-9]*$ ]]; then
    warn 'invalid run id or attempt.'
    return 0
  fi
  if [[ ! ${SOURCE_SHA:-} =~ ^[0-9a-f]{40}$ ]]; then
    warn 'source commit is unknown.'
    return 0
  fi

  local event conclusion build=${BUILD_RESULT:-} flows suite_seconds=null payload code
  case "${EVENT:-}" in
    pull_request|push|schedule|workflow_dispatch|workflow_call) event=$EVENT ;;
    *) event=workflow_call ;;
  esac
  case "$build" in success|failure|cancelled|skipped) ;; *) build=failure ;; esac
  if [[ $build == cancelled || $TEST_RESULT == cancelled ]]; then
    conclusion=cancelled
  elif [[ $build == success && $TEST_RESULT == success ]]; then
    conclusion=success
  else
    conclusion=failure
  fi

  if [[ $build == success ]]; then
    flows=$(for feature in "${features[@]}"; do flow_json "$feature"; done | jq -cs .) || {
      warn 'could not assemble flow results.'
      return 0
    }
    if [[ ${SUITE_STARTED_AT:-} =~ ^[1-9][0-9]*$ ]]; then
      suite_seconds=$(int_or_null "$(( $(date +%s) - SUITE_STARTED_AT ))")
    fi
  else
    flows='[]'
  fi

  payload=$(jq -cn \
    --argjson run_id "$RUN_ID" \
    --argjson run_attempt "$RUN_ATTEMPT" \
    --arg run_url "https://github.com/BCSDLab/KOIN_ANDROID/actions/runs/$RUN_ID" \
    --arg sha "$SOURCE_SHA" \
    --arg event "$event" \
    --argjson pr_number "$(int_or_null "${PR_NUMBER:-}")" \
    --arg conclusion "$conclusion" \
    --arg build "$build" \
    --argjson build_seconds "$(int_or_null "${BUILD_SECONDS:-}")" \
    --argjson suite_seconds "$suite_seconds" \
    --argjson flows "$flows" \
    '{run_id: $run_id, run_attempt: $run_attempt, run_url: $run_url, sha: $sha, event: $event,
      pr_number: $pr_number, conclusion: $conclusion, build: $build, build_seconds: $build_seconds,
      suite_seconds: $suite_seconds, flows: $flows}') || {
    warn 'could not assemble the payload.'
    return 0
  }

  # Read the Bearer header on stdin; do not put it in curl's argument list.
  # The upsert by (run_id, run_attempt) makes retries safe.
  code=$(curl -q --silent --show-error --proto '=https' --max-time 30 --retry 2 --retry-all-errors \
    --request POST --header @- --header 'Content-Type: application/json' \
    --data-binary "$payload" --output /dev/null --write-out '%{http_code}' \
    https://maestro.ethansup.net/api/projects/koin/ci-results <<< "Authorization: Bearer $MAESTRO_API_KEY")
  if [[ $code == 2[0-9][0-9] ]]; then
    printf 'Maestro results reported (HTTP %s): %s\n' "$code" "$(jq -c '{conclusion, build, flows: (.flows | map({name, status, reason}))}' <<< "$payload")"
    result_url="https://maestro.ethansup.net/result/$(jq -r .sha <<< "$payload")"
    printf 'Maestro result: %s\n' "$result_url"
    if [[ -n ${GITHUB_STEP_SUMMARY:-} ]]; then
      printf '### Maestro 결과\n%s\n' "$result_url" >> "$GITHUB_STEP_SUMMARY"
    fi
  else
    warn "maestro.ethansup.net returned HTTP ${code:-000}."
  fi
}

report || warn 'unexpected reporting error.'
exit 0
