@echo off
rem Detiene los microservicios: contenedores de docker compose (conserva el volumen de MySQL)
rem y los procesos java del modo H2. Uso: stop.bat [todo^|h2^|docker]  (por defecto: todo)
setlocal EnableExtensions
set "BACKEND=%~dp0.."
set "MODO=%~1"
if "%MODO%"=="" set "MODO=todo"

if /I not "%MODO%"=="h2" call :docker
if /I not "%MODO%"=="docker" (
  call :matar_java 8081
  call :matar_java 8082
)
echo Microservicios detenidos.
exit /b 0

:docker
docker info >nul 2>&1
if errorlevel 1 (echo Docker no esta disponible; se omiten los contenedores.& exit /b 0)
pushd "%BACKEND%"
docker compose down
popd
exit /b 0

rem Solo mata procesos java.exe que escuchan en el puerto (nunca el proxy de Docker Desktop).
:matar_java
for /f "tokens=5" %%p in ('netstat -ano ^| findstr /R /C:":%1 .*LISTENING"') do (
  tasklist /FI "PID eq %%p" 2>nul | findstr /I "java" >nul && (
    taskkill /PID %%p /F >nul && echo Detenido java ^(PID %%p^) en el puerto %1
  )
)
exit /b 0
