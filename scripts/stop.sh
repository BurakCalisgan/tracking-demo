#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SIGNOZ="$ROOT/apm/signoz/pours/deployment/compose.yaml"
docker compose -f "$ROOT/infrastructure/docker/docker-compose.yml" down
if [[ -f "$SIGNOZ" ]]; then docker compose -f "$SIGNOZ" down; fi
