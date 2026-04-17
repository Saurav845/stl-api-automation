#!/bin/bash
# Stop on failure, pipefail helps propagate errors in bash pipelines
set -euo pipefail

# 1. Capture Arguments
ENV=${1:-"staging"}
REST_ASSURED_SUITE=${2:-""}

echo "======================================"
echo " Starting Hybrid API QA Run: $ENV "
echo "======================================"

# 2. Run Keploy Tests First (Lightweight schema/api checking)
echo "▶️ Phase 1: Keploy Generated API Validation"
# We deliberately avoid setting -e for this specific block because Keploy failures shouldn't stop E2E
set +e
./scripts/run-keploy-gen-tests.sh "$ENV"
KEPLOY_EXIT=$?
set -e

if [ $KEPLOY_EXIT -ne 0 ]; then
    echo "⚠️ Keploy validations failed. Continuing to deeper Rest Assured core tests..."
else
    echo "✅ Keploy generated tests passed."
fi

# 3. Run Rest Assured Core Automations
echo "▶️ Phase 2: Rest Assured E2E Execution"
set +e
if [ -n "$REST_ASSURED_SUITE" ]; then
    echo "Running specific suite: $REST_ASSURED_SUITE"
    mvn clean test -Dtest="$REST_ASSURED_SUITE" -Denv="$ENV"
else
    echo "Running full Regression suite"
    mvn clean test -Denv="$ENV"
fi
REST_ASSURED_EXIT=$?
set -e

# 4. Generate Reporting
echo "▶️ Phase 3: Generating Hybrid QA Report"
if [ -f "generate_allure3_report.sh" ]; then
    ./generate_allure3_report.sh
else
    echo "Warning: Allure report script not found."
fi

# 5. Final validation status
if [ $KEPLOY_EXIT -ne 0 ] || [ $REST_ASSURED_EXIT -ne 0 ]; then
    echo "❌ Hybrid QA Run completed with failures. Check Allure dashboard."
    exit 1
else
    echo "✅ Hybrid QA Run successfully passed."
fi
