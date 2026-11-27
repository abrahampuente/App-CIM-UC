#!/bin/bash
# Se ejecuta solo la primera vez que se inicializa el volumen de MySQL.
# Crea una base por microservicio y le da permisos al usuario de la aplicación ($MYSQL_USER).
#
# El entrypoint de MySQL hace "source" de los .sh no ejecutables y ejecuta los que tienen +x.
# En Windows los archivos montados siempre se ven ejecutables, así que el script soporta ambos casos:
# con "source" usa docker_process_sql; ejecutado, se conecta por socket como root (contraseña aleatoria
# que el entrypoint exporta en MYSQL_ROOT_PASSWORD).
set -eo pipefail

if declare -F docker_process_sql >/dev/null; then
  ejecutar_sql() { docker_process_sql; }
else
  ejecutar_sql() { mysql --protocol=socket -uroot -p"${MYSQL_ROOT_PASSWORD}"; }
fi

ejecutar_sql <<EOSQL
CREATE DATABASE IF NOT EXISTS catalogo_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS vinculacion_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
GRANT ALL PRIVILEGES ON catalogo_db.* TO '${MYSQL_USER}'@'%';
GRANT ALL PRIVILEGES ON vinculacion_db.* TO '${MYSQL_USER}'@'%';
FLUSH PRIVILEGES;
EOSQL
echo "[init] Bases catalogo_db y vinculacion_db listas para ${MYSQL_USER}"
