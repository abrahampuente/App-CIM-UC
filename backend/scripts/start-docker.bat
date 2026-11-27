@echo off
rem Levanta MySQL + ms-catalogo + ms-vinculacion con docker compose y espera a que esten healthy.
rem Requiere Docker Desktop abierto. Si el modo H2 esta corriendo, detenlo antes (mismos puertos).
setlocal EnableExtensions
chcp 65001 >nul
cd /d "%~dp0.."
if not exist .env (
  copy /Y .env.example .env >nul
  echo Se creo backend\.env a partir de .env.example ^(valores de desarrollo^).
)
docker compose up --build -d --wait --wait-timeout 300
if errorlevel 1 (
  echo ERROR: los contenedores no quedaron healthy. Revisa: docker compose logs
  exit /b 1
)
docker compose ps
echo Listo (modo Docker/MySQL):
echo   ms-catalogo    -^> http://localhost:8081/swagger-ui.html
echo   ms-vinculacion -^> http://localhost:8082/swagger-ui.html
echo Para detener: backend\scripts\stop.bat
exit /b 0
