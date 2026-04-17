#!/bin/bash
set -euo pipefail

ENV=${1:-"local"}
TEST_SET=${2:-""} # Optional specific test-set to run

case "$ENV" in
  local)   BASE_URL="http://localhost:8080" ;;
  dev)     BASE_URL="https://api-dev.sportstech.app" ;;
  staging) BASE_URL="https://api-staging.sportstech.app" ;;
  prod)    BASE_URL="https://api.sportstech.app" ;;
  *)
    echo "❌ Unknown environment: $ENV"
    exit 1
    ;;
esac

KEPLOY_PATH="./keploy"
REPORT_PATH="target/allure-results/keploy-results.xml"

# Safety check: Prevent running Keploy if no tests are generated
if [ ! -d "${KEPLOY_PATH}/tests" ] || [ -z "$(ls -A ${KEPLOY_PATH}/tests | grep -v "\.gitkeep")" ]; then
    echo "⚠️  No generated Keploy testsuites found. Run 'keploy gen' first."
    exit 1
fi

mkdir -p "$(dirname "$REPORT_PATH")"

if [ -n "$TEST_SET" ]; then
    keploy test \
        --path "$KEPLOY_PATH" \
        --base-path "$BASE_URL" \
        --test-sets "$TEST_SET" \
        --delay 0 \
        --junitReportPath "$REPORT_PATH"
else
    keploy test \
        --path "$KEPLOY_PATH" \
        --base-path "$BASE_URL" \
        --delay 0 \
        --junitReportPath "$REPORT_PATH"
fi
