#!/bin/bash

# Define paths
PROJECT_DIR=$(pwd)
ALLURE_RESULTS="$PROJECT_DIR/target/allure-results"
ALLURE_REPORT="$PROJECT_DIR/target/site/allure-maven-plugin-v3"

# Check if persistent history exists and copy to results
if [ -d "$PROJECT_DIR/.allure-history" ]; then
    echo "Restoring history from persistent storage..."
    mkdir -p "$ALLURE_RESULTS/history"
    cp -r "$PROJECT_DIR/.allure-history/"* "$ALLURE_RESULTS/history/"
else
    echo "No persistent history found. This might be the first run."
fi

# Generate the report using npx allure 3
echo "Generating Allure 3 report..."
rm -rf "$ALLURE_REPORT"
npx -y allure@3.0.0-beta.18 generate "$ALLURE_RESULTS" -o "$ALLURE_REPORT" --report-name "API Automation Report"

# Save new history to persistent storage
if [ -d "$ALLURE_REPORT/history" ]; then
    echo "Saving history to persistent storage..."
    mkdir -p "$PROJECT_DIR/.allure-history"
    cp -r "$ALLURE_REPORT/history/"* "$PROJECT_DIR/.allure-history/"
fi

# Open the report
echo "Opening Allure 3 report..."
npx -y allure@3.0.0-beta.18 open "$ALLURE_REPORT"
