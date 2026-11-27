PROMPT MAESTRO — Proyecto CIMUCE (Evaluación Parcial 4, DSY1105)

## 1. Contexto
App Android "CIM UC Explora" (paquete cl.uc.cimuce), ya construida en Kotlin + Jetpack Compose + Material 3 + Navigation Compose, con MVVM y StateFlow. Tiene las pantallas Onboarding (Matchmaking por perfil), Inicio, Explorar (chips por tipo y área, búsqueda), Detalle (con bottom sheet relacional de integrantes), Novedades y Contacto, más un Modo Feria con QR simulado. Hoy los datos vienen de un ProyectoRepository en memoria. Las imágenes son drawables locales en res/drawable-nodpi (img_madera_1 a img_madera_6).

Ahora debe cumplir la pauta de la Evaluación Parcial 4:
- IE 3.1.1 App con todas las pantallas, formularios y flujos sin errores.
- IE 3.1.2 Microservicios Spring Boot con base de datos activa y endpoints funcionales.
- IE 3.1.3 Integración app ↔ microservicios con CRUD completo desde la interfaz.
- IE 3.1.4 API externa consumida con Retrofit, integrada visualmente y sin interferir con los microservicios propios.
- IE 3.2.1 Pruebas unitarias (JUnit + MockK) con cobertura ≥ 80 % de la lógica (ViewModel y Repository).
- IE 3.3.1 APK release firmado con .jks y su configuración en build.gradle.kts.
- IE 3.3.2 GitHub con commits técnicos (Trello queda FUERA de alcance).

Requerimientos adicionales del equipo:
- QR REAL con CameraX + ML Kit Barcode Scanning, manteniendo el flujo visual actual del Modo Feria.
- Persistencia local con Room (offline-first).

La regla original de "solo datos ficticios" (NF3) se mantiene: el backend usa datos sintéticos propios, sin bases productivas ni datos personales reales.

## 2. Reglas de autonomía (obligatorias)
Trabaja de forma autónoma y valida todo por tu cuenta:
- Después de cada cambio: compila (./gradlew assembleDebug), corre los tests (./gradlew testDebugUnitTest y mvn test en cada microservicio), levanta los servicios y prueba los endpoints con curl. Si algo falla, diagnostica y corrige sin preguntarme, hasta que todo quede en verde.
- Toma tú las decisiones técnicas razonables y déjalas registradas en CLAUDE.md, en la sección "Decisiones".
- Haz commits locales al cerrar cada fase, usando Conventional Commits (feat:, fix:, test:, docs:, chore:).
- Al final de cada fase entrega: resumen breve, archivos tocados, comandos de verificación ejecutados con su resultado, y pendientes.

SOLO detente a pedirme confirmación en estos casos:
1. Contraseñas, alias o datos del keystore (.jks), y cualquier credencial, token o API key.
2. Configurar un remoto de git, hacer push, crear repositorios o reescribir historial.
3. Instalar software en el sistema (JDK, Docker, MySQL) o cambiar configuraciones del sistema.
4. Borrar archivos que no hayas creado tú en esta sesión.
5. Subir de versión mayor AGP, Kotlin o Gradle (NO actualices AGP; si una dependencia lo exige, busca una versión compatible).
6. Cualquier cosa que exponga datos personales reales.

## 3. Arquitectura objetivo
Monorepo:
```
/ (proyecto Android actual)
/backend/ms-catalogo      (Spring Boot, puerto 8081)
/backend/ms-vinculacion   (Spring Boot, puerto 8082)
/backend/docker-compose.yml
/backend/postman/CIMUCE.postman_collection.json
/qr-codes/                (PNG de prueba para el escáner)
/keystore/                (fase de firma)
README.md, CLAUDE.md
```

Backend (ambos microservicios):
- Java 21 (o 17 si es el JDK disponible), Spring Boot 3.x, Maven Wrapper, Spring Web, Spring Data JPA, Validation, Actuator y springdoc-openapi (Swagger UI).
- Base de datos: MySQL 8 con el perfil "mysql" (vía docker-compose) y H2 en modo archivo con el perfil "h2" por defecto, para que funcione sin Docker en el laboratorio. Usa una base de datos separada por microservicio.
- Capas controller / service / repository / dto / entity / exception, con DTOs separados de las entidades.
- Bean Validation en los DTOs de entrada y @RestControllerAdvice con respuestas de error JSON uniformes ({timestamp, status, error, mensaje, campos}).
- Seed de datos sintéticos al iniciar (los mismos 26 ítems, 8 integrantes y 4 novedades del ProyectoRepository actual).
- Tests: JUnit 5 + Mockito para los services y @WebMvcTest para los controllers.

Android:
- Retrofit + OkHttp (logging interceptor solo en debug) + kotlinx.serialization (o Gson si encaja mejor con lo existente).
- Base URL en BuildConfig: http://10.0.2.2:8081/ y http://10.0.2.2:8082/ para el emulador; para un dispositivo físico, se configura en local.properties con la IP del PC. Agrega network_security_config que permita cleartext SOLO para 10.0.2.2, localhost y la IP configurada.
- Room con KSP (versión de KSP alineada con la versión exacta de Kotlin del proyecto).
- DataStore para el perfil del usuario y un dispositivoId (UUID generado una sola vez; no hay login).
- DI manual con un AppContainer (sin Hilt), para mantenerlo simple y testeable.
- Patrón offline-first: la UI observa Flows de Room; el repositorio refresca desde la API y guarda en Room; las escrituras se hacen en Room con un flag pendienteSync y se sincronizan con el backend al recuperar conexión o al refrescar.
- Si en el primer arranque la API no responde y Room está vacío, se carga el seed local actual. La app NUNCA debe mostrarse vacía ni caerse por falta de backend.
- Las imágenes siguen siendo locales: la API envía una imagenKey ("img_madera_3") que la app mapea a su drawable.
- Estado de UI con sealed interface UiState (Cargando / Exito / Error), con mensajes amigables y botón "Reintentar".

## 4. Contratos de API (base /api/v1)
ms-catalogo (8081):
- GET    /proyectos?tipo=&area=&q=
- GET    /proyectos/{id}
- POST   /proyectos | PUT /proyectos/{id} | DELETE /proyectos/{id}
- GET    /proyectos/{id}/integrantes
- GET    /proyectos/recomendados?perfil=EMPRESA|ACADEMIA|SECTOR_PUBLICO
- GET    /proyectos/qr/{codigoQr}      (resuelve un QR "CIMUC-P-001" a su proyecto)
- GET    /integrantes | GET /integrantes/{id} | GET /integrantes/{id}/proyectos
- GET    /novedades

ms-vinculacion (8082):
- POST   /solicitudes | GET /solicitudes?dispositivoId= | GET /solicitudes/{id} | PUT /solicitudes/{id} | DELETE /solicitudes/{id}
  Campos: nombre, organizacion, email, perfil, mensaje, idProyecto (opcional), estado (PENDIENTE | EN_REVISION | RESPONDIDA), dispositivoId y fechas.
- GET    /favoritos?dispositivoId= | POST /favoritos | DELETE /favoritos/{dispositivoId}/{idProyecto}
- POST   /escaneos | GET /escaneos?dispositivoId=   (registro de proyectos escaneados en la feria)

API externa (Open-Meteo, sin API key):
- GET https://api.open-meteo.com/v1/forecast?latitude=-33.45&longitude=-70.67&current=temperature_2m,relative_humidity_2m&timezone=America/Santiago

## 5. Plan por fases (cada una llega en un prompt aparte)
0. Auditoría del proyecto y preparación de git.
1. Microservicio ms-catalogo.
2. Microservicio ms-vinculacion + docker-compose + colección Postman.
3. Capa de red Android (Retrofit) + Room offline-first, migrando ProyectoRepository.
4. CRUD desde la UI: solicitudes (crear, listar, editar, eliminar) y favoritos sincronizados.
5. API externa Open-Meteo integrada en Inicio.
6. QR real: CameraX + ML Kit, manteniendo el flujo del Modo Feria.
7. Pruebas unitarias + Kover con cobertura ≥ 80 % verificada.
8. APK release firmado.
9. README final y revisión de entrega.

## 6. FASE 0
1. Guarda este documento como CLAUDE.md.
2. Audita el proyecto: estructura de paquetes, versiones (AGP, Kotlin, Compose BOM, Gradle, JDK), dependencias, si existe repositorio git, y si están instalados Java, Maven, Docker y MySQL en el sistema (solo verifica, no instales nada).
3. Verifica que ./gradlew assembleDebug compile. Si hay errores, corrígelos.
4. Si no existe git, inicialízalo. Crea o ajusta el .gitignore (Android + Java/Maven + IDE; excluye local.properties, keystore.properties, *.db y /build). NO ignores el .jks, porque la pauta exige subirlo.
5. Entrégame un diagnóstico: versiones, riesgos de compatibilidad (por ejemplo KSP vs. Kotlin, o el JDK para Spring Boot) y cualquier cosa que necesites que yo instale. Haz el commit "chore: auditoría inicial y CLAUDE.md".

## 7. Estado del entorno (auditoría Fase 0, 2026-11-26)
- AGP 9.4.1 (Kotlin integrado de AGP 9: no se aplica el plugin `org.jetbrains.kotlin.android`), Kotlin 2.2.10 (plugin compose), Gradle 9.6.0, Compose BOM 2026.02.01, Navigation 2.9.6, Lifecycle 2.9.4.
- compileSdk/targetSdk 37, minSdk 26, Java 11 como source/target.
- Gradle corre con el JBR de Android Studio (OpenJDK 25). JDK del sistema: Oracle JDK 21.0.9 (`C:\Program Files\Java\jdk-21`), JAVA_HOME no definido.
- Maven: no instalado → se usa Maven Wrapper (`mvnw`) en cada microservicio.
- Docker 29.7.2 + Compose v5.4.0 instalados; el daemon (Docker Desktop) no estaba corriendo durante la auditoría.
- MySQL local: no instalado → MySQL solo vía docker-compose; H2 archivo como perfil por defecto.
- Git: repo existente en `main`, remoto `origin` ya configurado (no se hace push sin autorización).

## Decisiones
- D0.1 Backend en Java 21 (JDK 21 disponible) con Spring Boot 3.x y Maven Wrapper (no hay Maven global).
- D0.2 H2 en modo archivo es el perfil por defecto; MySQL 8 solo con perfil `mysql` y docker-compose.
- D0.3 KSP: con Kotlin 2.2.10 usar la línea KSP2 compatible con AGP 9 Kotlin integrado (KSP ≥ 2.3.x, que ya no está atada a la versión exacta de Kotlin; si falla, `2.2.10-2.0.2`). No se sube Kotlin ni AGP.
- D0.4 `.gitignore` excluye local.properties, keystore.properties, *.db, build/ y archivos de IDE; los `.jks` NO se ignoran (la pauta exige subirlos).

### Fase 1 — ms-catalogo
- D1.1 Spring Boot **3.5.16** (start.spring.io ya solo ofrece 4.x, así que el pom se escribió a mano; de start.spring.io solo se tomó el Maven Wrapper 3.3.4 → Maven 3.10.2). springdoc-openapi **2.10.1** (su parent es Boot 3.5.16). JaCoCo 0.8.16.
- D1.2 Paquete base `cl.uc.cimuce.catalogo`; capas controller / service / repository / dto / entity / exception / mapper / config / validation. DTOs como `record`, mapper manual estático (`CatalogoMapper`).
- D1.3 Seed: `src/main/resources/seed/catalogo-seed.json`, **generado por script** desde `ProyectoRepository.kt` (textos idénticos: 26 ítems, 8 integrantes, 66 relaciones, 4 novedades). `SeedDataLoader` (CommandLineRunner) lo carga solo si la tabla `proyecto` está vacía. Ids IDENTITY: en una base nueva quedan 1..26 / 1..8 igual que en la app (se registra un WARN si no coincidieran). Se desactiva con `catalogo.seed.enabled=false`.
- D1.4 `imagenKey` = `img_madera_{(id-1)%6+1}` (misma rotación que la app). Novedades también llevan `imagenKey`.
- D1.5 Códigos QR `CIMUC-P-%03d` solo para los 12 ítems de tipo PROYECTO (CIMUC-P-001..012). Un PROYECTO creado sin `codigoQr` recibe `CIMUC-P-{id}` si está libre; un PUT sin `codigoQr` conserva el QR anterior. QR duplicado → 409. La resolución de QR ignora mayúsculas y espacios.
- D1.6 `areaTematica` y `estadoProyecto` siguen siendo texto (como en la app) validado con `@Pattern` contra los valores permitidos; `tipoContenido` y `perfilesAfines` se validan con la anotación propia `@ValorEnum` para devolver 400 por campo (no un error de parseo JSON).
- D1.7 Filtros de `GET /proyectos` en memoria en el service (catálogo chico; evita diferencias de collation entre H2 y MySQL): `tipo` como nombre de enum sin distinguir mayúsculas, `area` por igualdad normalizada, `q` contiene (título, área, descripciones), todo sin tildes ni mayúsculas. Valores inválidos de `tipo`/`perfil` → 400.
- D1.8 Errores: `{timestamp, status, error, mensaje, campos}`; `campos` siempre presente (objeto vacío si no aplica). Además de 400/404/409/500 se cubren 405 y 415. `server.error.include-stacktrace=never`.
- D1.9 Perfiles: `h2` por defecto (`spring.profiles.default`), archivo `./data/catalogo` relativo al directorio de ejecución (ignorado por git), consola en `/h2-console` solo en ese perfil. `mysql`: `DB_HOST`, `DB_PORT`, `DB_NAME` (cimuce_catalogo), `DB_USER` (cimuce), `DB_PASSWORD` (por defecto de desarrollo `cimuce_dev`; cambiar en entornos reales).
- D1.10 La regla de JaCoCo (≥ 80 % de líneas en el paquete `service`) está ligada a la fase `test`, así que `mvnw test` falla si no se cumple. Tests de contexto completo usan el perfil `test` (H2 en memoria).
  - (Fase 2) El valor por defecto de `DB_NAME` pasó a `catalogo_db`, igual que el script de init de MySQL.
- D1.11 Entorno Windows: ejecutar `mvnw` con `JAVA_HOME="C:\Program Files\Java\jdk-21"`. Para probar con curl desde Git Bash, los cuerpos con tildes deben enviarse con `--data-binary @archivo.json` (como argumento se convierten a ANSI y el servidor responde 400 "JSON no válido").

### Fase 2 — ms-vinculacion, Docker y Postman
- D2.1 **Credenciales MySQL de desarrollo** (confirmadas por el usuario): `DB_USER=cimuce` / `DB_PASSWORD=cimuce_dev`, solo para datos sintéticos. Están en `backend/.env.example`; `backend/.env` (copia local) está en .gitignore. El root de MySQL usa `MYSQL_RANDOM_ROOT_PASSWORD` (nunca se usa ni se versiona).
- D2.2 ms-vinculacion: paquete `cl.uc.cimuce.vinculacion`, misma base que ms-catalogo (Boot 3.5.16, springdoc 2.10.1, JaCoCo ≥ 80 % en `service` ligado a `test`), puerto 8082, H2 `./data/vinculacion`, MySQL `vinculacion_db`.
- D2.3 Fechas como `Instant` (JSON ISO-8601 en UTC, `hibernate.jdbc.time_zone=UTC`) **truncadas a milisegundos** en @PrePersist/@PreUpdate: si no, el POST devolvía nanosegundos y el GET microsegundos (la BD los recorta). Para que `fechaActualizacion` salga actualizada en la respuesta, PUT/PATCH usan `saveAndFlush`.
- D2.4 Reglas: `estado` opcional en POST (PENDIENTE por defecto) y en PUT (se conserva si se omite); `dispositivoId` no cambia en PUT; RESPONDIDA es final: PUT o PATCH a otro estado → 409 (PATCH al mismo estado = no-op 200); DELETE de una RESPONDIDA sí se permite. `dispositivoId` se valida como UUID y se guarda en minúsculas. `GET /solicitudes`, `/favoritos` y `/escaneos` exigen `dispositivoId` (400 si falta), para no listar datos de otros dispositivos.
- D2.5 Endpoints extra para que `Location` apunte a algo real: `GET /favoritos/{dispositivoId}/{idProyecto}` y `GET /escaneos/{id}`. `Escaneo` guarda además `tituloProyecto` (copia al momento del escaneo) para listar el historial sin consultar el catálogo. La respuesta del POST incluye `favoritoCreado` (true/false).
- D2.6 `codigoQr` de escaneo validado con `^(?i)CIMUC-P-\d{3}$` (400 si el formato no corresponde; 404 si el formato es válido pero no existe). Se normaliza a mayúsculas.
- D2.7 `CatalogoClient` usa el `RestClient.Builder` autoconfigurado; los timeouts de 3 s se fijan con `spring.http.client.connect-timeout/read-timeout` (propiedades verificadas en Boot 3.5.16), así `@RestClientTest` con MockRestServiceServer sigue funcionando. 404 del catálogo → Optional vacío → 404 propio; cualquier otra falla (conexión, timeout, 5xx) → 503 "Servicio de catálogo no disponible". Crear una solicitud **sin** `idProyecto` no depende del catálogo.
- D2.8 Docker: Dockerfile multi-stage (`maven:3.9-eclipse-temurin-21` → `eclipse-temurin:21-jre`), usuario `cimuce` sin privilegios, HEALTHCHECK con curl a `/actuator/health`. `mysql:8` (resolvió a 8.4.13) con utf8mb4, volumen `cimuce_mysql-data`, puerto expuesto solo en `127.0.0.1:3307`. `docker compose up --wait` espera los healthchecks.
- D2.9 Init de MySQL (`backend/mysql/init/01-bases.sh`): en Windows los archivos montados se ven ejecutables, así que el entrypoint los **ejecuta** (no les hace `source`) y `docker_process_sql` no existe. El script soporta ambos modos (si no hay `docker_process_sql`, se conecta por socket como root). Si el init falla, hay que borrar el volumen (`docker compose down -v`), porque MySQL no lo reintenta.
- D2.10 Scripts en `backend/scripts`: `start-h2` compila solo si hace falta (.sh) o siempre (.bat), deja logs en `backend/logs/`; `stop` mata **solo procesos java** que escuchan en 8081/8082 (nunca el proxy de Docker Desktop) y hace `docker compose down` sin `-v`. En .sh el java en segundo plano se lanza con `< /dev/null` (si no, en Windows hereda la tubería de salida y el script parece colgado). En .bat `mvnw.cmd` se llama con ruta absoluta (si `NoDefaultCurrentDirectoryInExePath` está activo, cmd no busca en la carpeta actual) y la pausa usa `ping` (`timeout` falla sin consola). `.gitattributes` fija LF para `.sh`/`mvnw` y CRLF para `.bat`/`.cmd`.
- D2.11 Postman: la colección (51 requests en 5 carpetas) y el environment los genera `backend/postman/generar_coleccion.py`. Cada request tiene un test de status, y los errores además validan el formato uniforme. La colección se puede volver a ejecutar con el mismo `dispositivoId` (limpia el favorito que crea el escaneo). newman no está instalado; se validó con un runner propio en Python que ejecuta el JSON real.

### Fase 3 — Retrofit + Room offline-first
- D3.1 Versiones elegidas para compilar con **Kotlin 2.2.10 sin subirlo** (se revisó qué Kotlin exige cada biblioteca): kotlinx-serialization **1.9.0** (1.10+ exige Kotlin 2.3/2.4), coroutines 1.10.2, Retrofit 3.0.0 + `converter-kotlinx-serialization` oficial 3.0.0, OkHttp/logging 4.12.0 (los que usa Retrofit 3), Room **2.8.5** con el plugin `androidx.room` (`schemaDirectory("$projectDir/schemas")`), DataStore 1.2.0, MockK 1.14.12. **KSP 2.3.14**: la línea 2.3.x es independiente de la versión de Kotlin y funciona con el Kotlin integrado de AGP 9 (verificado; resuelve D0.3). AGP y Kotlin no se tocaron.
- D3.2 `network_security_config.xml` **se genera** en el build (tarea `generarNetworkSecurityConfig` + `androidComponents.onVariants { sources.res.addGeneratedSourceDirectory }`), porque un XML de recursos no puede leer `local.properties`. Permite cleartext solo para 10.0.2.2, localhost y `api.host`; base-config sin cleartext. `BuildConfig.CATALOGO_BASE_URL/VINCULACION_BASE_URL = http://{api.host|10.0.2.2}:8081|8082/`.
- D3.3 El logging de OkHttp (nivel BASIC) está en `src/debug` (`interceptoresDeDepuracion()`); `src/release` devuelve una lista vacía y el artefacto ni se incluye (`debugImplementation`). Timeouts de 10 s. JSON: `ignoreUnknownKeys`, `explicitNulls = false` (para no enviar `estado: null` en PUT), `coerceInputValues`.
- D3.4 DTOs verificados contra `/v3/api-docs` real: ids `Long` (int64) → `Int` en dominio/Room; enums como `String` en los DTOs (un valor nuevo del backend no rompe el parseo: el ítem se omite). `Resultado<T>` (Exito/Error) + `ApiError(tipo, mensaje, campos, status)`; `TipoError`: IOException → SIN_CONEXION, 400/422 → VALIDACION, 404 → NO_ENCONTRADO, 409 → CONFLICTO, el resto (incluido 503) → SERVIDOR con el `mensaje` del backend.
- D3.5 Room v1 (`cimuce.db`, esquema exportado en `app/schemas`) con TODAS las tablas: proyecto (perfilesAfines "EMPRESA,ACADEMIA" vía TypeConverter; textoBusqueda = campos normalizados unidos por "\n" para que no haya coincidencias entre campos; índice único en codigoQr), integrante, proyecto_integrante (PK compuesta, FK CASCADE, índices, columna `orden` para conservar el orden del equipo), novedad, favorito (PK idProyecto, sin FK al catálogo para que reemplazarlo no borre favoritos), solicitud y escaneo (localId + remoteId único + estadoSync). Los enums simples se guardan como TEXT nativo de Room.
- D3.6 Filtro de texto con `instr()` (no `LIKE`), para que `%` y `_` escritos por el usuario no actúen como comodines; recomendados con `instr(',' || perfilesAfines || ',', ',X,')`. Integrantes de un proyecto con JOIN ordenado por `orden` (un @Junction no garantiza orden); proyectos de un integrante con `@Relation/@Junction` (`IntegranteConProyectos`).
- D3.7 `refrescar()` descarga proyectos, integrantes y novedades en paralelo y luego `/proyectos/{id}/integrantes` de cada ítem (26 GET; así se conserva el orden del equipo sin agregar endpoints al backend), y reemplaza el catálogo en una sola `@Transaction`. Un `Mutex` evita refrescos simultáneos. Si falla y Room está vacío, carga `SeedLocal` (el antiguo `ProyectoRepository`, que ahora implementa `FuenteSeed` y también alimenta los @Preview). `EstadoCatalogo` (refrescando, ultimoError, origen SERVIDOR/CACHE/SEED) controla el banner.
- D3.8 Momentos de refresco: al crear `AppViewModel` (apertura), pull-to-refresh en Inicio y Explorar, botón "Reintentar" del banner, y `CimuceApplication` al recuperar red (`registerDefaultNetworkCallback`, saltándose el primer valor). `onLost` emite `false` de inmediato: consultar `activeNetwork` ahí seguía diciendo `true` y se perdía la transición (detectado en el emulador). El indicador del pull-to-refresh solo aparece si el refresco lo pidió el usuario.
- D3.9 Favoritos y Modo Feria ya están en Room (solo locales hasta la Fase 4): marcar como favorito → `PENDIENTE_AGREGAR`; quitar uno que nunca se sincronizó → se borra; quitar uno sincronizado → `PENDIENTE_ELIMINAR` (se oculta); volver a marcarlo → `SINCRONIZADO`. El Modo Feria (QR simulado hasta la Fase 6) elige un ítem **con codigoQr**, inserta un `escaneo` `PENDIENTE_CREAR` y el favorito en una transacción (`database.withTransaction`, inyectada como lambda para poder testearla).
- D3.10 DataStore `preferencias`: perfil, `dispositivo_id` (UUID creado una sola vez con `edit` atómico) y `ultima_sincronizacion`. `CimUcApp` decide una sola vez el destino inicial (`PRINCIPAL` si ya hay perfil, si no `ONBOARDING`). "Cambiar perfil" (Contacto) navega a ONBOARDING con `popUpTo(PRINCIPAL, inclusive)`.
- D3.11 DI manual: `CimuceApplication` + `AppContainer`/`AppContainerImpl` (lazy). Todos los ViewModels salen de `AppViewModelProvider.Factory` (`viewModelFactory { initializer { } }`, con `createSavedStateHandle()` para Explorar y Detalle). `UiState` (Cargando/Exito/Error); el Error a pantalla completa solo aparece si no hay ningún dato. Repositorios con dispatcher y reloj inyectables.
- D3.12 docker-compose: access log de Tomcat a stdout (`SERVER_TOMCAT_ACCESSLOG_*`, patrón `%h "%r" %s %{ms}Tms`) para ver los requests de la app con `docker compose logs`. En Tomcat 10 `%D` está en microsegundos, por eso se usa `%{ms}T`.
- D3.13 Pruebas en emulador: con `adb` la pantalla puede estar apagada (`mWakefulness=Asleep`) y `screencap` sale negro; usar `input keyevent KEYCODE_WAKEUP` y `svc power stayon true`.

### Fase 4 — CRUD de solicitudes y sincronización con ms-vinculacion
- D4.1 N+1 eliminado: `GET /api/v1/proyectos-integrantes` (ms-catalogo) devuelve `{idProyecto, idIntegrante, orden}` con una proyección JPQL (`ParProyectoIntegrante`) ordenada por proyecto e `idRelacion`; `RelacionService` numera `orden` dentro de cada equipo. El refresco de la app pasa de 29 a **4 GET** en paralelo (verificado en el access log). Commit aparte `perf(ms-catalogo)`.
- D4.2 Room **v2** con `AutoMigration(1→2)`: solo agrega `solicitud.errorSync` (nullable) y `solicitud.camposError` (`TEXT NOT NULL DEFAULT '{}'`, Map↔JSON vía TypeConverter). Se probó instalando sobre la v1 con datos: la migración preserva todo. (D3.5 buscaba evitar migraciones; esta columna nació de un requisito nuevo, "400 con error visible en el registro").
- D4.3 Motor de sincronización `data/sync/VinculacionRepository(Impl)`: escritura en Room con `estadoSync` → `sincronizar()` (Mutex) = push solicitudes (crear/actualizar/eliminar) → favoritos (agregar/eliminar) → escaneos (crear) → pull de las 3 listas por `dispositivoId` (en paralelo) y reconciliación en una transacción (`Transaccionador`). En la reconciliación, para lo SINCRONIZADO manda el servidor (actualiza, inserta lo nuevo y borra lo que ya no existe allá); lo PENDIENTE_* local no se pisa.
- D4.4 Respuestas: SIN_CONEXION corta la pasada (todo sigue pendiente, sin pull); SERVIDOR (incluido el 503 "catálogo no disponible") deja el registro pendiente pero sigue con el resto y con el pull; favorito 409 → SINCRONIZADO; favorito o escaneo 404/400 → se descarta (el proyecto o QR no existe); DELETE 404 → se borra localmente; PUT 404 → se borra y se avisa; PUT 409 → `GET /solicitudes/{id}`, se revierte al servidor y se emite un aviso (Snackbar en Contacto) + `ResultadoEnvio.Conflicto`; 400/404 al crear → `errorSync` + `camposError` en el registro (no se reintenta hasta que el usuario lo edite; editar limpia el error).
- D4.5 `crearSolicitud`/`actualizarSolicitud` esperan una pasada completa y devuelven `ResultadoEnvio` (Enviada / Pendiente / Rechazada / Conflicto / Fallida) para que el formulario muestre el DialogExito correcto o los errores por campo. Si una creación es rechazada, el formulario pasa a **editar ese mismo registro** (no crea duplicados). Editar una que nunca llegó al servidor sigue siendo PENDIENTE_CREAR (POST, no PUT). El estado nunca se envía desde la app (solo cambia en el servidor).
- D4.6 Disparadores: apertura (AppViewModel), recuperación de red (CimuceApplication), después de cada escritura (formulario, ♡, Modo Feria), pull-to-refresh y cada vez que se entra a Contacto (`LaunchedEffect`). WorkManager: `OneTimeWorkRequest` único `sincronizacion-vinculacion` (KEEP, CONNECTED, backoff EXPONENTIAL desde 15 s) que se programa siempre que quedan pendientes reintentables; el Worker devuelve `retry` ante SIN_CONEXION/SERVIDOR. Verificado con la app en segundo plano: RETRY → backend arriba → SUCCESS a los ~60 s.
- D4.7 Formulario `ui/screens/solicitud`: `FormularioSolicitudSheet` (ModalBottomSheet, NF2) + `FormularioSolicitudViewModel` (clave fija "formulario-solicitud" por pantalla; `iniciar()` en cada apertura con un flag `rememberSaveable`) + `ValidadorSolicitud` con las mismas reglas y la misma regex de email que el backend (sobre el texto sin espacios extremos, que es lo que se envía). Errores al perder el foco y al enviar; los 400 del backend se muestran en su campo (`idProyecto` → "Proyecto relacionado"; los campos sin control van al mensaje general). Contador `n/1000`. `AperturaFormulario` y `ResultadoFormulario` son `Serializable` para `rememberSaveable`.
- D4.8 Integración: el CTA "Contactar →" de Detalle abre el formulario con el proyecto precargado; el sheet del integrante cierra con animación y abre el formulario con "Me interesa colaborar con {nombreCorto}…". Contacto reemplaza el formulario en línea por la tarjeta "Envíanos tu solicitud" con el botón "Nueva solicitud", y agrega "MIS SOLICITUDES" (`TarjetaSolicitud` + `ChipEstadoSolicitud`: PENDIENTE ámbar, EN_REVISION azul, RESPONDIDA verde; ícono nube ok / nube tachada / error). Editar en RESPONDIDA se ve deshabilitado y al tocarlo muestra un tooltip (`TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above)`, disponible en material3 1.4.0). Eliminar: AlertDialog → oculta la tarjeta → Snackbar "Deshacer" de exactamente 5 s (Indefinite + `withTimeoutOrNull`, en sincronía con el `delay` del ViewModel); si el ViewModel se destruye antes, la eliminación confirmada se ejecuta igual en `scopeApp`.
- D4.9 Al desmarcar un favorito ya sincronizado, este queda PENDIENTE_ELIMINAR y se oculta. El Modo Feria envía el favorito antes que el escaneo (orden del push): el servidor responde `favoritoCreado=false` y no hay duplicados.
- D4.10 Colores nuevos en `Color.kt` (ChipAmbar*, ChipAzul*, TextoError). La acción del Snackbar usa Caramelo (el acento de la app), no el morado por defecto de Material. Banner offline acortado a "Sin conexión · datos guardados" (`maxLines = 1`).
- D4.11 Pruebas en emulador: se controla la UI con un script propio sobre `uiautomator dump` (toca por texto o content-desc, con coincidencia exacta `=Texto`), no por coordenadas fijas. `adb shell input text` no admite tildes: los textos de prueba van en ASCII. El dump tarda 1–2 s, así que para probar el "Deshacer" de 5 s se toca el Snackbar directo por coordenadas.

### Fase 5 — Open-Meteo y corrección de email
- D5.0 Validación de email de la app alineada con el backend (`ValidadorSolicitud.emailValido`): replica Hibernate `@Email` (parte local de "átomos" separados por un solo punto, máx. 64; etiquetas de dominio sin guion inicial o final, máx. 63, dominio ≤ 255, y acepta en el dominio los mismos caracteres que en la parte local, incluido "_") más `Formatos.REGEX_EMAIL` (punto obligatorio y extensión de 2+). Se verificaron 21 casos contra el servidor real (POST /solicitudes: 201/400) y se copiaron a los tests. Las partes locales entre comillas no se aceptan (Hibernate sí las acepta; no tienen uso real aquí).
- D5.1 Open-Meteo vive aparte de los microservicios: `data/remote/externo` (`OpenMeteoApi`, DTOs, `ClienteOpenMeteo` con su propio Retrofit, OkHttp con 10 s, Json y logging solo en debug), `data/clima` (`ClimaRepository`, caché `clima_prefs`) y `domain/clima` (Kotlin puro). HTTPS: `network_security_config` sin cambios. Probado con los microservicios detenidos: el clima siguió cargando datos en vivo (200) mientras el catálogo mostraba "Sin conexión".
- D5.2 DTOs verificados con una llamada real; la respuesta se guarda como fixture de los tests (`app/src/test/resources/openmeteo/santiago.json`) y `ClimaRepositoryImplTest` la sirve con MockWebServer (valida el parseo real y los query params). `current.time` llega en hora local sin offset; los arreglos horarios se tratan como `Double?`.
- D5.3 CHE con Hailwood–Horrobin (Simpson 1973, USDA Wood Handbook) en °F internamente; la humedad se acota a 0–100. Comprobado: 21 °C/65 % = 11,97 %, 21 °C/30 % = 6,17 %, 100 % ≈ 28,8 % (saturación de las fibras). Clasificación: < 12 Óptimo (verde), 12–16 inclusive Moderado (ámbar), > 16 Alta (café). weather_code (WMO) → texto en español + `IconoClima` (dominio), traducido a íconos Material en la UI.
- D5.4 El caché guarda el JSON crudo de Open-Meteo **por ciudad** con su fecha (claves `pronostico_<CIUDAD>` / `descargado_<CIUDAD>`), más la ciudad elegida (`ciudad`). Ante cualquier falla (sin red, 4xx/5xx, JSON inesperado) se usa el caché de esa ciudad, marcado `desactualizado`; sin caché, un error amigable ("Sin conexión: aún no hay datos del clima guardados" / "No pudimos obtener el clima…").
- D5.5 `ClimaViewModel` es propio de la tarjeta (no se mezcla con `InicioViewModel`): carga la ciudad persistida al iniciar y cada vez que cambia; `refrescar()` conserva los datos visibles mientras recarga; `alAbrir()` (en un `LaunchedEffect` de Inicio) no duplica la primera carga. El pull-to-refresh de Inicio refresca el catálogo y el clima. La tarjeta también aparece en los estados de carga y de error del catálogo (independencia).
- D5.6 UI: "CONDICIONES PARA LA MADERA HOY" + ⓘ (diálogo de 3 oraciones), tarjeta blanca de 20 dp con chips `ChipFiltro(pequeno = true)` (la fila se desplaza sola hasta la ciudad elegida porque los 4 chips no caben), temperatura serif 32sp, humedad y CHE con coma decimal (es-CL), chip de clasificación, 12 barras en Canvas (0–100 %, las > 85 % en verde oscuro) con las horas abajo, y el pie "Fuente: Open-Meteo · actualizado hace X" o "Datos guardados · hace X". Hay `@Preview` de todos los estados.
- D5.7 Dependencia de test nueva: `okhttp3:mockwebserver` 4.12.0 (la misma versión de OkHttp).

### Fase 6 — Escáner QR real (CameraX + ML Kit)
- D6.1 CameraX **1.6.0** (Kotlin 2.1; la 1.7.0 subiría kotlin-stdlib del APK a 2.2.20) con camera-core/camera2/lifecycle/view y `camera-mlkit-vision` (`MlKitAnalyzer`); ML Kit `barcode-scanning` **17.3.0** (modelo bundled: funciona sin conexión y sin Play Services). Manifest: `CAMERA` + `uses-feature camera.any required=false`.
- D6.2 `domain/qr/QrParser` (Kotlin puro): trim + mayúsculas; acepta `CIMUC-P-000` y `cimuc://proyecto/CIMUC-P-000` (con o sin "/" final); el resto es "Código no reconocido".
- D6.3 QR de prueba: tarea `./gradlew generarQrsFeria` (root `build.gradle.kts`) con ZXing 3.5.4 **solo en el classpath del buildscript** (el APK tiene 0 clases ZXing). Lee títulos y áreas del seed de ms-catalogo, genera `qr-codes/CIMUC-P-001..012.png` (600×600, margen de 4 módulos, corrección M, verde CIM UC sobre blanco) y `qr-codes/feria.html` (A4 imprimible), y copia `CIMUC-P-001.png` a `app/src/androidTest/assets/qr/`.
- D6.4 Capas: `EscanerQrViewModel` (máquina de estados sin CameraX: SinPermiso → Escaneando → Resolviendo → Exito | YaGuardado | Error → Escaneando; Error es un aviso de 2 s durante el que la cámara sigue leyendo; debounce de 2,5 s por contenido; "Seguir escaneando" reinicia la ventana para no releer al tiro el mismo QR) / `EscanerQrDialog` (Compose: permisos, overlay, diálogos) / `ui/screens/escaner/camara/VistaCamaraQr` (todo lo de CameraX). **Fase 7: excluir de la cobertura solo `ui.screens.escaner.camara.*` y los composables de UI.**
- D6.5 Cámara: `ImageAnalysis` con `STRATEGY_KEEP_ONLY_LATEST` y `MlKitAnalyzer` solo `FORMAT_QR_CODE`; se usan los resultados solo cuando el estado acepta códigos (pausa al resolver). Se vincula en ON_RESUME y se libera en ON_PAUSE y al cerrar (`unbindAll`, `lector.close()`, `executor.shutdown()`); verificado con `dumpsys media.camera` (CONNECT/DISCONNECT por cada apertura, pausa, reanudación y cierre; "Active Camera Clients: []" tras cerrar). Linterna solo si `hasFlashUnit()`. Cámara trasera o, si no hay, la frontal.
- D6.6 Permisos: pantalla previa "Usamos la cámara solo para leer códigos QR del stand" → `RequestPermission`; si tras negar `shouldShowRequestPermissionRationale` es false (negativa permanente) se muestra "Abrir ajustes" (`ACTION_APPLICATION_DETAILS_SETTINGS`). Al volver (`LifecycleResumeEffect`) se vuelve a consultar el permiso y la cámara se vincula sola. El ingreso manual (validado con QrParser; el campo abre con el foco y el cursor tras "CIMUC-P-") funciona siempre.
- D6.7 Resolución (`CatalogoRepository.buscarPorCodigoQr`): Room primero (`codigoQr COLLATE NOCASE`, sirve offline); si no está, `GET /proyectos/qr/{codigo}` y se guarda con `@Upsert` (no REPLACE, que borraría en cascada las relaciones). 404 → aviso "No hay ningún proyecto con el código …"; sin conexión y fuera de Room → "Sin conexión: no se pudo verificar …". Registro con `FeriaRepository` (escaneo PENDIENTE_CREAR + favorito, en una transacción) + `sincronizarEnSegundoPlano()`; offline queda pendiente y lo envía WorkManager.
- D6.8 `DialogExito` admite un botón secundario opcional (borde verde); con él, descartar el diálogo equivale al secundario. Éxito: "¡Proyecto guardado!" / "{titulo} se agregó a Mis guardados"; ya guardado: título del proyecto / "Ya tenías este proyecto en Mis guardados"; botones "Ver proyecto" (cierra el escáner y navega a detalle/{id}) y "Seguir escaneando". Se eliminaron `AppViewModel.guardarDesdeFeria`, `DialogEscaneoFeria` y el proyecto aleatorio simulado; `ModoFeria.kt` conserva solo las piezas visuales (`EncabezadoModoFeria`, `MarcoEscaner`).
- D6.9 Observado en el emulador: el primer `POST /favoritos` tras ~25 min de inactividad tardó 11,5 s en el servidor (> timeout de 10 s de la app); WorkManager reintentó mientras el primero seguía en curso, la restricción única del favorito lo rechazó (409) y el motor lo marcó SINCRONIZADO: un solo favorito, sin duplicados (el manejo de 409 de D4.4 cubre esta carrera).
- D6.10 Pruebas con permisos por adb: `pm revoke` (y `pm set-permission-flags … user-fixed` para simular "No volver a preguntar"); restaurar con `pm clear-permission-flags … user-fixed` + `pm grant`. El póster de la escena virtual del emulador (`adb emu virtualscene-image wall …`) no queda frente a la cámara: encuadrarlo requiere mover la cámara a mano; la decodificación real la cubre el test instrumentado.

### Fase 7 — Auditoría, pruebas y cobertura
- D7.1 **Latencia en frío (10–11,6 s)**: la causa no era el pool. Hay 0 advertencias de Hikari en los logs, y cuando MySQL cierra todas las conexiones (`KILL`) el pool se recupera en ~0,3 s. Las demoras ocurrieron a la vez en los dos servicios y en endpoints distintos, con el host sin memoria (commit 41,9/43,5 GB, ~26 000 páginas/s, la VM de WSL con 490 MB residentes) y JVM sin límite (`MaxRAMPercentage=75` de la VM de 7,6 GB). Corrección: `mem_limit` 512m por microservicio y 640m para MySQL, JVM con `MaxRAMPercentage=60` + Serial GC + `-Xss512k` + `ExitOnOutOfMemoryError`, MySQL con `innodb_buffer_pool_size=128M` y `performance_schema=OFF` (huella de 1,25 GB a 0,75 GB). Hikari (perfil mysql) se endureció de todos modos: pool 2..5, `keepalive-time` 60 s, `max-lifetime` 15 min (< `wait_timeout` de 8 h), `connection-timeout` 5 s y `validation-timeout` 2 s. Medido tras 27 min de inactividad: 0,17–0,32 s. Cambiar `.wslconfig` o la memoria de Docker Desktop es configuración del sistema: queda como recomendación.
- D7.2 Timeouts de la app: connect 5 s, read y write 15 s, `callTimeout` 20 s. El peor caso del servidor es ≈ 11 s (5 s esperando una conexión del pool + 3 s + 3 s hacia ms-catalogo), así que la app ya no abandona una escritura que el servidor sí completa. Open-Meteo sigue con 10 s (es un cliente aparte).
- D7.3 Respaldo: `allowBackup=false` y reglas explícitas que excluyen todo (API 26–30 y 31+, cloud y device-transfer). Restaurar el `dispositivo_id` en otro teléfono duplicaría la identidad ante ms-vinculacion, y `cimuce.db` tiene datos personales de las solicitudes.
- D7.4 Kover **0.9.11** (compatible con Kotlin 2.2.10 y AGP 9; ni AGP ni Kotlin cambiaron) y Turbine **1.2.1** (coroutines 1.10.2 y stdlib 2.1.21). Variant `debug`: `koverXmlReportDebug` / `koverHtmlReportDebug`. `koverVerifyDebug` (≥ 80 % de líneas) corre con `./gradlew check`.
- D7.5 Exclusiones de Kover, con su motivo:
  - `@Composable`/`@Preview`, `ui.theme`, `ui.components`, `ui.navigation` y los archivos de pantallas, sheets y diálogos (`*ScreenKt*`, `*SheetKt*`, `*DialogKt*`, `SheetRelacionesKt`, `TarjetaClimaKt`, `ModoFeriaKt`, `CimUcAppKt`, `ComposableSingletons`): UI declarativa que se valida en el emulador; sus decisiones viven en los ViewModels, que sí se miden.
  - `ui.screens.escaner.camara`: CameraX + ML Kit necesitan cámara real; la decodificación la cubre el test instrumentado.
  - `MainActivity`, `CimuceApplication`, `di.*` y `AppViewModelProvider`: arranque y cableado de la DI manual, sin lógica propia.
  - `MonitorConexionAndroid`, `ProgramadorWorkManager`, `TransaccionadorRoom`, `CimuceDatabase` e `InterceptoresRed`: envoltorios que solo delegan en APIs de Android (ConnectivityManager, WorkManager, Room.databaseBuilder, logging); la lógica de decisión está en clases probadas (`SincronizacionWorker.resultadoDeTrabajo`, el motor de sync). La migración de Room la cubre `MigracionCimuceDatabaseTest`.
  - `data.remote.dto` y `data.remote.externo.*Dto*`: DTOs `@Serializable` sin lógica; su parseo se prueba con MockWebServer.
  - Código generado: `*_Impl*` (Room), `*$$serializer` (kotlinx.serialization) y `BuildConfig`.
- D7.6 Tests de ViewModels con `MainDispatcherRule` (Unconfined por defecto; Standard para el "Deshacer" de 5 s en tiempo virtual) y `CatalogoFalso` (sobre `SeedLocal`). Los tests de DataStore usan `DataStoreEnMemoria`, porque en Windows el DataStore de archivo falla de forma intermitente al renombrar el `.tmp` entre escrituras seguidas.
- D7.7 JaCoCo del backend: ≥ 85 % de líneas en `service` y en el módulo, ≥ 80 % de ramas en el módulo (antes ≥ 80 % solo en `service`).
- D7.8 Código muerto eliminado: `observarProyectoConIntegrantes`/`ProyectoConIntegrantes`, `observarPorTipo`, `SolicitudDao.obtenerPorRemoteId` y `Resultado.map`. Los métodos de escritura de `CatalogoApi` (crear, editar y eliminar proyecto) se mantienen como cliente completo del contrato, aunque la UI no los usa.
- D7.9 La colección Postman tiene 52 requests (no 51): cubre las 26 operaciones de `/v3/api-docs` (13 por servicio), varias con casos de error, más `/actuator/health`.

### Fase 8 — Idempotencia, hallazgos bajos y APK release
- D8.1 **Idempotencia de `POST /solicitudes`** (A2, aprobado): `idCliente` (UUID) es opcional en `SolicitudRequest` y viene en `SolicitudResponse`; columna `id_cliente` (no actualizable) con `@UniqueConstraint uk_solicitud_dispositivo_cliente (dispositivo_id, id_cliente)`. `SolicitudService.crearIdempotente` busca primero `(dispositivoId, idCliente)` normalizados en minúsculas: si existe responde 200 (sin `Location` y sin consultar ms-catalogo); si no, crea con 201. Una carrera entre dos POST (`DataIntegrityViolationException`) se resuelve en el controller leyendo la ganadora. En PUT se ignora. Sin `idCliente`, el comportamiento es el de antes.
- D8.2 App: Room **v3** (`AutoMigration(2→3)`, `solicitud.idCliente` TEXT nullable). `crearSolicitud` genera el UUID (generador inyectable `nuevoIdCliente`); una fila v2 pendiente recibe su clave antes del primer POST. Si el POST repetido devuelve datos distintos a los locales (el usuario editó entre el POST perdido y el reintento), la fila se enlaza con el `remoteId` y la edición se envía en seguida como PUT. La reconciliación no inserta una copia de un ítem del servidor cuyo `idCliente` coincide con una creación local aún sin `remoteId`. `aEntity(idClienteLocal)` conserva la clave local si el servidor no la tiene.
- D8.3 `IdempotenciaBackendRealTest`: un MockWebServer hace de proxy al ms-vinculacion real, reenvía el primer POST y devuelve `SocketPolicy.NO_RESPONSE`. Timeout de lectura de 8 s, porque un backend recién recreado puede tardar más de 2 s. Se omite con `assumeTrue` si `localhost:8082/actuator/health` no responde.
- D8.4 B5: un usuario MySQL por microservicio (`cimuce_catalogo` / `cimuce_vinculacion`, contraseñas de desarrollo `*_dev` confirmadas por el usuario), creados por `mysql/init/01-bases.sh` a partir de `CATALOGO_DB_*` / `VINCULACION_DB_*` (docker-compose y `.env.example`). El healthcheck de MySQL usa el usuario del catálogo. Reemplaza el usuario único de D2.1. Si cambian las credenciales, hay que recrear el volumen (`docker compose down -v`).
- D8.5 B2: `ErrorResponseOpenApiCustomizer` (springdoc `OpenApiCustomizer`, uno por servicio) agrega el schema `ErrorResponse` y, cuando faltan, las respuestas 400 y 500 a todas las operaciones, 404 si la ruta tiene variables o la operación escribe, 409 en POST/PUT/PATCH y 503 en las escrituras de ms-vinculacion.
- D8.6 Postman: 57 requests en 6 carpetas (nueva "Idempotencia": el prerequest genera `{{idCliente}}` con `{{$guid}}` en cada corrida; 201 → 200 → una sola → DELETE). Se valida con un runner propio en Python que ejecuta la colección real contra el backend (57/57).
- D8.7 Emulador: tras ~23 h encendido con el host sin RAM, WindowManager e InputDispatcher pierden la sincronía del foco y aparecen ANR "no focused window" en la app y en Google Play Services. Reiniciar el emulador lo resuelve (3/3 repeticiones limpias). Antes de una demo o un smoke test largo: `adb reboot`.
- D8.8 **Firma release**: `keystore/cimuce-release.jks` (PKCS12, alias `cimuce`, RSA 2048, 10 000 días, DN con OU "Equipo CIMUCE"; se versiona). La contraseña, entregada por el usuario, solo está en `keystore.properties` (ignorado); `keystore.properties.example` se versiona con marcadores. Si no hay archivo, se usan las variables de entorno `CIMUCE_STORE_FILE/STORE_PASSWORD/KEY_ALIAS/KEY_PASSWORD`. Sin credenciales, `packageRelease`/`bundleRelease` fallan con un mensaje claro y el debug no se ve afectado. La acción `doFirst` captura un `val` local: si referenciara el script, rompería el configuration cache. Firma v2 + v3 (v1 desactivada por `minSdk 26`). versionName `1.0.0`.
- D8.9 **R8** (B8): `isMinifyEnabled` + `isShrinkResources` (reemplazan el bloque `optimization { enable = false }` de la plantilla). En AGP 9 las reglas van en `app/src/main/keepRules/rules.keep` (no hay `proguard-rules.pro`). Reglas propias: `SourceFile,LineNumberTable`; companion y `serializer()` de los `@Serializable` de `cl.uc.cimuce.**` más sus `$$serializer`; `Signature` y las interfaces de API para Retrofit; el constructor del `SincronizacionWorker`; y `-keep class * implements com.google.firebase.components.ComponentRegistrar { public <init>(); }`, porque sin esta última ML Kit fallaba en release con `NoSuchMethodException` (sus registrars se instancian por reflexión desde `<meta-data>`). dex: 80,9 MB (debug) → 4,8 MB. APK de 25,7 MB, del que ~20 MB son la biblioteca nativa del modelo bundled de ML Kit en 4 ABIs.
- D8.10 El APK firmado se copia a `release/CIMUCE-v1.0.0-release.apk` (versionado) y la verificación (apksigner + keytool, sin contraseñas) a `docs/firma/verificacion-apk.txt`. Antes de instalar el release hay que desinstalar el debug (la firma es distinta), y antes de `connectedDebugAndroidTest` hay que desinstalar el release.

### Fase 9 — README final y entrega
- D9.1 Se integró `origin/main` con un merge normal (sin rebase ni force): el remoto solo tenía el `README.md` del MVP subido desde la web. El README final conserva lo útil de esa versión (badges, descripción del MVP, autor y aviso de datos ficticios) y lo reemplaza por las 6 secciones de la pauta más arquitectura, stack, pruebas, seguridad, estructura y solución de problemas.
- D9.2 Proyecto individual: Abraham Puente (@abrahampuente). Sin número de equipo, sección ni docente (decisión del usuario).
- D9.3 `.idea/`: solo se versionan `inspectionProfiles/` y `codeStyles/` (recomendación de JetBrains para proyectos Gradle). `misc.xml`, `gradle.xml`, `deviceManager.xml`, `deploymentTargetSelector.xml`, etc. dependen de cada máquina y salieron del índice con `git rm --cached` (las copias locales se conservan).
- D9.4 Capturas en `docs/capturas/`: 01–03 son la salida real de `apksigner`, `keytool` y la lista de archivos, convertida a PNG con Pillow (sin contraseñas); 04–08 son el APK release corriendo en el emulador (reducidas a 540 px de ancho). Los reportes de `docs/cobertura/` se regeneraron con el código final.
- D9.5 El bloque Mermaid del README se validó con el parser real (mermaid 10.9.1 en el navegador: 12 nodos y 12 aristas), y los 29 enlaces relativos apuntan a archivos versionados.
