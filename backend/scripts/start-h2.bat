@echo off
rem Levanta ms-catalogo (8081) y ms-vinculacion (8082) con H2 en archivo, SIN Docker.
rem Cada servicio queda en su propia ventana minimizada; logs en backend\logs\.
rem Usa JAVA_HOME si esta definido (JDK 21); si no, el java del PATH.
setlocal EnableExtensions
chcp 65001 >nul
set "BACKEND=%~dp0.."
set "LOGS=%BACKEND%\logs"
if not exist "%LOGS%" mkdir "%LOGS%"
if defined JAVA_HOME (set "JAVA=%JAVA_HOME%\bin\java.exe") else (set "JAVA=java")

call :levantar ms-catalogo 8081 || goto :fallo
call :levantar ms-vinculacion 8082 || goto :fallo
call :esperar ms-catalogo 8081 || goto :fallo
call :esperar ms-vinculacion 8082 || goto :fallo
echo Listo (modo H2). Para detener: backend\scripts\stop.bat
exit /b 0

:levantar
curl -fs http://localhost:%2/actuator/health 2>nul | findstr /C:"UP" >nul && (echo %1 ya esta corriendo en el puerto %2& exit /b 0)
echo Compilando %1...
pushd "%BACKEND%\%1"
rem Ruta explicita: si NoDefaultCurrentDirectoryInExePath esta activo, cmd no busca en la carpeta actual
call "%BACKEND%\%1\mvnw.cmd" -B -q -DskipTests package
if errorlevel 1 (popd & echo ERROR: no se pudo compilar %1 & exit /b 1)
start "%1" /MIN cmd /c ""%JAVA%" -jar target\%1-1.0.0.jar > "%LOGS%\%1.log" 2>&1"
popd
echo Iniciando %1 (log: backend\logs\%1.log)
exit /b 0

:esperar
set /a INTENTOS=0
:esperar_bucle
curl -fs http://localhost:%2/actuator/health 2>nul | findstr /C:"UP" >nul && (echo   OK  %1 -^> http://localhost:%2/swagger-ui.html& exit /b 0)
set /a INTENTOS+=1
if %INTENTOS% GEQ 90 (echo   ERROR: %1 no respondio en 90 s. Revisa backend\logs\%1.log & exit /b 1)
rem ping como pausa de 1 s: "timeout" falla cuando la entrada no es una consola
ping -n 2 127.0.0.1 >nul
goto :esperar_bucle

:fallo
echo No se pudieron levantar los microservicios.
exit /b 1
