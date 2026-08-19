#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
"$ROOT/scripts/stop.sh"
docker volume rm tracking-demo_postgres-data 2>/dev/null || true
echo "PostgreSQL demo data removed. SigNoz data is intentionally preserved."
