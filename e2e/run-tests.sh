#!/bin/sh
# Waits until the UI and the backend answer through nginx, then runs the tests.
# Extra arguments go to Maven, e.g. -Dtest=VideosPageSmokeTest.
set -eu

: "${BASE_URL:?BASE_URL is not set}"
WAIT_SEC="${WAIT_SEC:-180}"

echo "Waiting for ${BASE_URL}/api/videos (up to ${WAIT_SEC} s)"
elapsed=0
until curl -fsS -o /dev/null "${BASE_URL}/api/videos"; do
    if [ "$elapsed" -ge "$WAIT_SEC" ]; then
        echo "System is not up after ${WAIT_SEC} s" >&2
        exit 1
    fi
    sleep 3
    elapsed=$((elapsed + 3))
done

exec ./mvnw -B test "$@"
