#!/usr/bin/env bash
set -euo pipefail
BASE_URL="${BASE_URL:-http://localhost:8080}"
COUNT="${COUNT:-20}"
for ((i=1; i<=COUNT; i++)); do curl -sS -o /dev/null -w '%{http_code}\n' "$BASE_URL/api/demo/error" || true; done
