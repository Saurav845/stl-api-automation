#!/bin/bash

# Generate Allure 3 report for the LAST test execution only (no historical trends).
#
# Fixed issues vs original script:
#   1. set -e caused silent exit on any failure — replaced with explicit error
#      handling so failures print a clear diagnostic and exit non-zero.
#   2. allure open blocked the terminal forever (HTTP server) — now runs in the
#      background, waits 3 s to confirm startup, then prints the URL and exits.
#   3. Large result sets (80k+ files) take minutes with no feedback — script now
#      prints file count and a time-warning before starting generation.
#   4. allure@3.x writes output into $REPORT/awesome/ (plugin subdir) — script
#      now prints the exact browseable path and passes the correct dir to open.

set -uo pipefail

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
ALLURE_RESULTS="$PROJECT_DIR/target/allure-results"
ALLURE_REPORT="$PROJECT_DIR/target/site/allure3-fresh"
ALLURE_NPM_PACKAGE="allure@3.0.0-beta.18"
OPEN_PORT=8080

# ── Resolve the Allure 3 runner ─────────────────────────────────────────────

find_allure_runner() {
    if command -v npx >/dev/null 2>&1; then
        echo "npx -y $ALLURE_NPM_PACKAGE"
        return 0
    fi
    if command -v npm >/dev/null 2>&1; then
        echo "npm exec --yes --package $ALLURE_NPM_PACKAGE -- allure"
        return 0
    fi
    return 1
}

ALLURE_RUNNER="$(find_allure_runner || true)"

if [ -z "$ALLURE_RUNNER" ]; then
    echo "ERROR: Neither 'npx' nor 'npm' is available on PATH."
    echo "Install Node.js (https://nodejs.org) so that npx/npm are available, then re-run."
    exit 1
fi

# ── Validate results directory ───────────────────────────────────────────────

if [ ! -d "$ALLURE_RESULTS" ] || [ -z "$(ls -A "$ALLURE_RESULTS" 2>/dev/null)" ]; then
    echo "ERROR: No allure results found at:"
    echo "  $ALLURE_RESULTS"
    echo "Run the tests first (e.g. mvn test -Denv=staging), then re-run this script."
    exit 1
fi

RESULT_FILE_COUNT=$(ls "$ALLURE_RESULTS" | wc -l | tr -d ' ')
echo "Found $RESULT_FILE_COUNT files in $ALLURE_RESULTS"

if [ "$RESULT_FILE_COUNT" -gt 50000 ]; then
    echo "WARNING: Large result set detected ($RESULT_FILE_COUNT files)."
    echo "  Generation may take 3-10 minutes — please wait for the 'Report ready' message."
fi

# ── Strip history so the report shows this run only ─────────────────────────

if [ -d "$ALLURE_RESULTS/history" ]; then
    echo "Removing history from results (fresh run only)..."
    rm -rf "$ALLURE_RESULTS/history"
fi

# ── Clean previous output ────────────────────────────────────────────────────

echo "Cleaning previous report..."
rm -rf "$ALLURE_REPORT"

# ── Generate ─────────────────────────────────────────────────────────────────
#
# allure@3.x writes its output into $ALLURE_REPORT/<plugin-name>/ (e.g. /awesome/).
# The generate command itself is silent; progress appears only when it finishes.

echo "Generating Allure 3 report (last execution only)..."
echo "  Results : $ALLURE_RESULTS"
echo "  Output  : $ALLURE_REPORT"

if ! eval "$ALLURE_RUNNER generate \"$ALLURE_RESULTS\" \
        -o \"$ALLURE_REPORT\" \
        --report-name \"API Automation Report - Last Run\"" 2>&1; then
    echo ""
    echo "ERROR: allure generate failed."
    echo ""
    echo "Troubleshoot manually:"
    echo "  $ALLURE_RUNNER generate \"$ALLURE_RESULTS\" -o \"$ALLURE_REPORT\""
    echo ""
    echo "Common causes:"
    echo "  - npx failed to download $ALLURE_NPM_PACKAGE (check network / npm registry)"
    echo "  - A malformed result JSON in $ALLURE_RESULTS"
    echo "  - Insufficient disk space or file-descriptor limits"
    exit 1
fi

echo ""
echo "Report ready."
echo "  Report root : $ALLURE_REPORT"
if [ -f "$ALLURE_REPORT/index.html" ]; then
    echo "  index.html  : $ALLURE_REPORT/index.html"
fi
echo ""

# ── Serve ────────────────────────────────────────────────────────────────────
#
# Run allure open in the background so this script can exit cleanly.
# allure open serves $ALLURE_REPORT and auto-routes browsers to the plugin subdir.

echo "Starting report server on port $OPEN_PORT (background)..."
eval "$ALLURE_RUNNER open \"$ALLURE_REPORT\" --port $OPEN_PORT" &
SERVER_PID=$!

# Give the server a moment to bind to the port.
sleep 3

if kill -0 "$SERVER_PID" 2>/dev/null; then
    echo ""
    echo "Report is live at: http://localhost:$OPEN_PORT"
    echo ""
    echo "Server PID $SERVER_PID is running in the background."
    echo "To stop it: kill $SERVER_PID"
    echo ""
    # Try to open in the default browser (macOS / Linux).
    if command -v open >/dev/null 2>&1; then
        open "http://localhost:$OPEN_PORT"
    elif command -v xdg-open >/dev/null 2>&1; then
        xdg-open "http://localhost:$OPEN_PORT"
    fi
else
    echo ""
    echo "WARNING: Server exited immediately. Start it manually:"
    echo "  $ALLURE_RUNNER open \"$ALLURE_REPORT\" --port $OPEN_PORT"
    echo ""
    echo "Or open the report file directly:"
    echo "  open \"$ALLURE_REPORT/index.html\""
fi
