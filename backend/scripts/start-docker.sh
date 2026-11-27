#!/usr/bin/env bash
# Levanta MySQL + ms-catalogo + ms-vinculacion con docker compose y espera a que estén healthy.
# Requiere Docker Desktop abierto. Si el modo H2 está corriendo, detenlo antes (mismos puertos).
set -euo pipefail

BACKEND="$(cd "$(dirname "$0")/.." && pwd)"
cd "$BACKEND"
if [ ! -f .env ]; then
  cp .env.example .env
  echo "Se creó backend/.env a partir de .env.example (valores de desarrollo)."
fi

docker compose up --build -d --wait --wait-timeout 300
docker compose ps
echo "Listo (modo Docker/MySQL):"
echo "  ms-catalogo    -> http://localhost:8081/swagger-ui.html"
echo "  ms-vinculacion -> http://localhost:8082/swagger-ui.html"
echo "Para detener: backend/scripts/stop.sh"
