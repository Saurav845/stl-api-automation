#!/bin/bash

# Define paths
PROJECT_DIR=$(pwd)
ALLURE_RESULTS="$PROJECT_DIR/target/allure-results"
ALLURE_REPORT="$PROJECT_DIR/target/site/allure-maven-plugin"

# Check if persistent history exists and copy to results
if [ -d "$PROJECT_DIR/.allure-history" ]; then
    echo "Restoring history from persistent storage..."
    mkdir -p "$ALLURE_RESULTS/history"
    cp -r "$PROJECT_DIR/.allure-history/"* "$ALLURE_RESULTS/history/"
else
    echo "No persistent history found. This might be the first run."
fi

# Generate the report using Maven (to save history for next time)
echo "Generating Allure report to persistence..."
mvn allure:report
# Save new history to persistent storage
if [ -d "$ALLURE_REPORT/history" ]; then
    echo "Saving history to persistent storage..."
    mkdir -p "$PROJECT_DIR/.allure-history"
    cp -r "$ALLURE_REPORT/history/"* "$PROJECT_DIR/.allure-history/"
fi
# Open the report using allure:serve to avoid CORS/Loading issues
echo "Opening report with allure:serve..."
mvn allure:serve
