#!/usr/bin/env bash
# Runs the UI e2e tests in an isolated Docker Compose stack (project "monitoring-e2e"):
# starts the whole system + selenium/standalone-chrome, runs the tests, and always removes
# the stack with its volumes - on success, on test failure, on error and on Ctrl+C.
#
# Usage: e2e/run.sh [maven args], e.g. e2e/run.sh -Dtest=UploadTest
# Results: e2e/target/surefire-reports/, failure snapshots in e2e/target/failures/
set -uo pipefail

cd "$(dirname "$0")/.."
compose=(docker compose -p monitoring-e2e -f docker-compose.yml -f docker-compose.e2e.yml --profile app)

cleanup() {
    echo "Removing the e2e stack"
    "${compose[@]}" --profile e2e down -v --remove-orphans
}
trap cleanup EXIT
trap 'exit 130' INT TERM

"${compose[@]}" up -d --build --wait || exit 1
"${compose[@]}" run --rm --build e2e "$@"
