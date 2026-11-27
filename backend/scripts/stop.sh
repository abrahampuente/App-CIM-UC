#!/usr/bin/env bash
# Detiene los microservicios: contenedores de docker compose (conserva el volumen de MySQL) y procesos java del modo H2.
# Uso: stop.sh [todo|h2|docker]   (por defecto: todo)
set -uo pipefail

BACKEND="$(cd "$(dirname "$0")/.." && pwd)"
MODO="${1:-todo}"

detener_docker() {
  if command -v docker >/dev/null 2>&1 && docker info >/dev/null 2>&1; then
    (cd "$BACKEND" && docker compose down)
  else
    echo "Docker no está disponible; se omiten los contenedores."
  fi
}

# Mata solo procesos java que escuchan en el puerto (nunca otros, p. ej. el proxy de Docker Desktop).
matar_java_en_puerto() {
  local puerto=$1
  if command -v netstat >/dev/null 2>&1 && command -v taskkill >/dev/null 2>&1; then   # Windows (Git Bash)
    for pid in $(netstat -ano | grep -E "[:.]$puerto[[:space:]].*LISTENING" | awk '{print $NF}' | sort -u); do
      if tasklist //FI "PID eq $pid" 2>/dev/null | grep -qi "java"; then
        taskkill //PID "$pid" //F >/dev/null && echo "Detenido java (PID $pid) en el puerto $puerto"
      fi
    done
  elif command -v lsof >/dev/null 2>&1; then                                              # Linux / macOS
    for pid in $(lsof -ti "tcp:$puerto" -sTCP:LISTEN); do
      if ps -p "$pid" -o comm= | grep -qi "java"; then
        kill "$pid" && echo "Detenido java (PID $pid) en el puerto $puerto"
      fi
    done
  fi
}

detener_h2() {
  for nombre in ms-catalogo ms-vinculacion; do
    pidfile="$BACKEND/logs/$nombre.pid"
    if [ -f "$pidfile" ]; then
      kill "$(cat "$pidfile")" 2>/dev/null || true
      rm -f "$pidfile"
    fi
  done
  sleep 1
  matar_java_en_puerto 8081
  matar_java_en_puerto 8082
}

case "$MODO" in
  docker) detener_docker ;;
  h2) detener_h2 ;;
  *) detener_docker; detener_h2 ;;
esac
echo "Microservicios detenidos."
