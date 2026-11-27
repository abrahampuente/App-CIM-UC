#!/usr/bin/env bash
# Levanta ms-catalogo (8081) y ms-vinculacion (8082) con H2 en archivo, SIN Docker.
# Uso: backend/scripts/start-h2.sh   (logs en backend/logs/)
# Variables opcionales: JAVA_HOME (JDK 21), RECOMPILAR=1 para forzar el build.
set -euo pipefail

BACKEND="$(cd "$(dirname "$0")/.." && pwd)"
LOGS="$BACKEND/logs"
mkdir -p "$LOGS"
JAVA="java"
[ -n "${JAVA_HOME:-}" ] && JAVA="$JAVA_HOME/bin/java"

sano() { curl -fs "http://localhost:$1/actuator/health" 2>/dev/null | grep -q '"UP"'; }

compilar_si_hace_falta() {
  local nombre=$1 jar="$BACKEND/$1/target/$1-1.0.0.jar"
  if [ "${RECOMPILAR:-0}" = "1" ] || [ ! -f "$jar" ] || \
     [ -n "$(find "$BACKEND/$nombre/src" "$BACKEND/$nombre/pom.xml" -newer "$jar" -print -quit)" ]; then
    echo "Compilando $nombre..."
    (cd "$BACKEND/$nombre" && ./mvnw -B -q -DskipTests package)
  fi
}

levantar() {
  local nombre=$1 puerto=$2
  if sano "$puerto"; then
    echo "$nombre ya está corriendo en el puerto $puerto"
    return
  fi
  compilar_si_hace_falta "$nombre"
  (cd "$BACKEND/$nombre" && nohup "$JAVA" -jar "target/$nombre-1.0.0.jar" > "$LOGS/$nombre.log" 2>&1 < /dev/null & echo $! > "$LOGS/$nombre.pid")
  echo "Iniciando $nombre (log: backend/logs/$nombre.log)"
}

esperar() {
  local nombre=$1 puerto=$2
  for _ in $(seq 1 90); do
    if sano "$puerto"; then
      echo "  OK  $nombre -> http://localhost:$puerto/swagger-ui.html"
      return 0
    fi
    sleep 1
  done
  echo "  ERROR: $nombre no respondió en 90 s. Últimas líneas del log:"
  tail -n 20 "$LOGS/$nombre.log" || true
  return 1
}

levantar ms-catalogo 8081
levantar ms-vinculacion 8082
esperar ms-catalogo 8081
esperar ms-vinculacion 8082
echo "Listo (modo H2). Para detener: backend/scripts/stop.sh"
