#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────────────────
# test.sh — Run Maven tests with the correct environment secrets loaded.
#
# Usage:
#   ./scripts/test.sh [ENV] [MAVEN_ARGS...]
#
# Examples:
#   ./scripts/test.sh dev                                      # all tests, dev
#   ./scripts/test.sh staging -Dtest="SmoveTrainingTest"       # single test
#   ./scripts/test.sh dev -Dtest="RegressionSuite" -Dsla.mode=HARD
#   ./scripts/test.sh staging -Dgroups="smoke"
#
# ENV defaults to "dev" when omitted.
# ─────────────────────────────────────────────────────────────────────────────
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"

# ── Resolve environment ───────────────────────────────────────────────────────
ENV="${1:-dev}"
# Shift the env arg away so $@ contains only the remaining Maven args
if [[ $# -ge 1 ]]; then shift; fi

ENV_FILE="$PROJECT_ROOT/env/${ENV}.env"

# ── Validate env file exists ──────────────────────────────────────────────────
if [[ ! -f "$ENV_FILE" ]]; then
  echo "[ERROR] Env file not found: $ENV_FILE"
  echo "        Available environments:"
  ls "$PROJECT_ROOT/env/"*.env 2>/dev/null | xargs -I{} basename {} .env | grep -v template | sed 's/^/          /'
  echo "        Copy env/template.env to env/${ENV}.env and fill in credentials."
  exit 1
fi

# ── Load secrets into current shell (export each KEY=VALUE line) ──────────────
echo "[INFO]  Loading secrets from $ENV_FILE"
set -a
# shellcheck disable=SC1090
source "$ENV_FILE"
set +a

# ── Validate required variables are set and non-empty ─────────────────────────
REQUIRED_VARS=(STL_TEST_USER_EMAIL STL_TEST_USER_PASSWORD STL_API_KEY)
MISSING=()
for var in "${REQUIRED_VARS[@]}"; do
  if [[ -z "${!var:-}" ]]; then
    MISSING+=("$var")
  fi
done
if [[ ${#MISSING[@]} -gt 0 ]]; then
  echo "[ERROR] The following required variables are not set in $ENV_FILE:"
  for var in "${MISSING[@]}"; do
    echo "          $var"
  done
  exit 1
fi

echo "[INFO]  Environment : $ENV"
echo "[INFO]  User        : $STL_TEST_USER_EMAIL"
echo "[INFO]  Running     : mvn test -Dapp.env=$ENV $*"
echo "────────────────────────────────────────────────────────────────────────"

# ── Execute Maven ─────────────────────────────────────────────────────────────
cd "$PROJECT_ROOT"
mvn test -Dapp.env="$ENV" "$@"
