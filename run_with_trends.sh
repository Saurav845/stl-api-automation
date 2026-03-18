#!/bin/bash

# Configuration
TEST_SUITE="TrendSuite"
APP_ENV="prod"
ALLURE_RESULTS_DIR="target/allure-results"
ALLURE_REPORT_DIR="target/site/allure-maven-plugin"

echo "============================================="
echo "Running Tests with Allure Trends Integration"
echo "============================================="

# 1. Backup History from previous report (if exists)
if [ -d "$ALLURE_REPORT_DIR/history" ]; then
    echo "[INFO] Found previous history. Copying to results directory..."
    mkdir -p "$ALLURE_RESULTS_DIR/history"
    cp -R "$ALLURE_REPORT_DIR/history/"* "$ALLURE_RESULTS_DIR/history/"
else
    echo "[INFO] No previous history found. Starting fresh trends."
fi

# 2. Run Tests (Clean is important to clear old results, but we saved history first if needed... wait, clean deletes target)
# If we run 'mvn clean', we lose the history we just copied to target/allure-results if we did it before.
# BUT 'mvn clean' also deletes target/site/allure-maven-plugin where the history comes from!
# So we need to:
# a) Backup history to a temp location OUTSIDE target.
# b) Run mvn clean test.
# c) Restore history to target/allure-results.

if [ -d "$ALLURE_REPORT_DIR/history" ]; then
    echo "[INFO] Backing up history to /tmp/allure-history..."
    rm -rf /tmp/allure-history
    mkdir -p /tmp/allure-history
    cp -R "$ALLURE_REPORT_DIR/history/"* /tmp/allure-history/
fi

echo "[INFO] Running Clean Test..."
mvn clean test -Dtest=$TEST_SUITE -Dapp.env=$APP_ENV

# 3. Restore History
if [ -d "/tmp/allure-history" ]; then
    echo "[INFO] Restoring history to $ALLURE_RESULTS_DIR/history..."
    mkdir -p "$ALLURE_RESULTS_DIR/history"
    cp -R /tmp/allure-history/* "$ALLURE_RESULTS_DIR/history/"
fi

# 4. Copy Categories
if [ -f "src/test/resources/categories.json" ]; then
    echo "[INFO] Copying categories.json to relevant directories..."
    # Copy to results (for generation)
    cp "src/test/resources/categories.json" "$ALLURE_RESULTS_DIR/"
fi

# 5. Generate Report
echo "[INFO] Generating Allure Report..."
mvn allure:report

echo "============================================="
echo "Allure Report Generated with Trends!"
echo "To view, run: npx allure serve $ALLURE_RESULTS_DIR"
echo "============================================="
