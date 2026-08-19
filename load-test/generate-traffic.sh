#!/usr/bin/env bash
set -euo pipefail
BASE_URL="${BASE_URL:-http://localhost:8080}"
COUNT="${COUNT:-100}"
for ((i=1; i<=COUNT; i++)); do
  curl -fsS "$BASE_URL/api/demo/random" >/dev/null || true
done
echo "Generated $COUNT mixed requests."
