#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SIGNOZ_DIR="$ROOT/apm/signoz"
if command -v foundryctl >/dev/null 2>&1; then
  :
elif [[ -x "$HOME/.local/bin/foundryctl" ]]; then
  export PATH="$HOME/.local/bin:$PATH"
else
  curl -fsSL https://signoz.io/foundry.sh | bash
  export PATH="$HOME/.local/bin:$PATH"
fi
foundryctl cast -f "$SIGNOZ_DIR/casting.yaml" -p "$SIGNOZ_DIR/pours"
build_service() {
  local directory="$1"
  if [[ -x "$directory/mvnw" ]]; then (cd "$directory" && ./mvnw clean package -DskipTests); else (cd "$directory" && mvn clean package -DskipTests); fi
}
build_service "$ROOT/microservices/order-service"
build_service "$ROOT/microservices/payment-service"
docker compose -f "$ROOT/infrastructure/docker/docker-compose.yml" up -d --build
echo "Order API: http://localhost:8080 | Payment API: http://localhost:8081 | SigNoz: http://localhost:3301"
