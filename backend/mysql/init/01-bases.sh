#!/bin/bash
# Se ejecuta solo la primera vez que se inicializa el volumen de MySQL.
# Crea una base por microservicio y un usuario por microservicio con permisos SOLO sobre su base
# (mínimo privilegio, Fase 8 / B5): cimuce_catalogo → catalogo_db, cimuce_vinculacion → vinculacion_db.
#
# El entrypoint de MySQL hace "source" de los .sh no ejecutables y ejecuta los que tienen +x.
# En Windows los archivos montados siempre se ven ejecutables, así que el script soporta ambos casos:
# con "source" usa docker_process_sql; ejecutado, se conecta por socket como root (contraseña aleatoria
# que el entrypoint exporta en MYSQL_ROOT_PASSWORD).
set -eo pipefail

: "${CATALOGO_DB_USER:?falta CATALOGO_DB_USER}" "${CATALOGO_DB_PASSWORD:?falta CATALOGO_DB_PASSWORD}"
: "${VINCULACION_DB_USER:?falta VINCULACION_DB_USER}" "${VINCULACION_DB_PASSWORD:?falta VINCULACION_DB_PASSWORD}"

if declare -F docker_process_sql >/dev/null; then
  ejecutar_sql() { docker_process_sql; }
else
  ejecutar_sql() { mysql --protocol=socket -uroot -p"${MYSQL_ROOT_PASSWORD}"; }
fi

ejecutar_sql <<EOSQL
CREATE DATABASE IF NOT EXISTS catalogo_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS vinculacion_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE USER IF NOT EXISTS '${CATALOGO_DB_USER}'@'%' IDENTIFIED BY '${CATALOGO_DB_PASSWORD}';
GRANT ALL PRIVILEGES ON catalogo_db.* TO '${CATALOGO_DB_USER}'@'%';

CREATE USER IF NOT EXISTS '${VINCULACION_DB_USER}'@'%' IDENTIFIED BY '${VINCULACION_DB_PASSWORD}';
GRANT ALL PRIVILEGES ON vinculacion_db.* TO '${VINCULACION_DB_USER}'@'%';

FLUSH PRIVILEGES;
EOSQL
echo "[init] catalogo_db → ${CATALOGO_DB_USER}; vinculacion_db → ${VINCULACION_DB_USER} (cada usuario solo ve su base)"
