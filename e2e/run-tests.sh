#!/bin/sh
# Entry point of the e2e container: waits for the UI, the backend and the browser,
# then runs the tests. Extra arguments go to Maven, e.g. -Dtest=UploadTest.
set -eu

: "${BASE_URL:?BASE_URL is not set}"
: "${BROWSER_REMOTE_URL:?BROWSER_REMOTE_URL is not set}"
WAIT_SEC="${WAIT_SEC:-180}"
THREADS="${E2E_THREADS:-3}"

# wait_for <name> <command...>: repeats the command until it succeeds or WAIT_SEC passes.
wait_for() {
    name="$1"; shift
    elapsed=0
    until "$@" >/dev/null 2>&1; do
        if [ "$elapsed" -ge "$WAIT_SEC" ]; then
            echo "$name is not ready after ${WAIT_SEC} s" >&2
            exit 1
        fi
        sleep 3
        elapsed=$((elapsed + 3))
    done
    echo "$name is ready"
}

wait_for "UI + backend (${BASE_URL}/api/videos)" curl -fsS "${BASE_URL}/api/videos"
wait_for "Selenium (${BROWSER_REMOTE_URL})" sh -c "curl -fsS '${BROWSER_REMOTE_URL}/status' | grep -q '\"ready\": *true'"

exec ./mvnw -o -B test \
    -Djunit.jupiter.execution.parallel.config.fixed.parallelism="$THREADS" \
    -Djunit.jupiter.execution.parallel.config.fixed.max-pool-size="$THREADS" \
    "$@"
