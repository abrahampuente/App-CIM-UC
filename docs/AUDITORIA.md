# Auditoría técnica — CIM UC Explora (Fase 7A)

Revisión independiente del monorepo (app Android, `backend/ms-catalogo`, `backend/ms-vinculacion`, `qr-codes/`), hecha el 2026-11-27 sobre el commit `a6db901`. No se confió en los resúmenes previos: cada punto se verificó ejecutando builds, tests, `curl`, `docker` o el emulador.

Entorno: Windows 11, AGP 9.4.1, Kotlin 2.2.10, Gradle 9.6.0, JDK 21 (backend), Docker 29.7.2 con 3 contenedores (`cimuce-mysql` 8.4, `cimuce-ms-catalogo`, `cimuce-ms-vinculacion`) y emulador Pixel 4a (`emulator-5554`).

## 1. Línea base (antes de cualquier cambio)

| Comando | Resultado |
|---|---|
| `./gradlew assembleDebug testDebugUnitTest lintDebug` | ✅ BUILD SUCCESSFUL. **94 tests JVM**, 0 fallas. Lint: **0 errores, 24 advertencias** (14 GradleDependency, 8 NewerVersionAvailable, 1 AndroidGradlePluginVersion, 1 ModifierParameter) |
| `./gradlew connectedDebugAndroidTest` | ✅ 2/2 (`DecodificacionQrMlKitTest`, `ExampleInstrumentedTest`) |
| `ms-catalogo: mvnw test` | ✅ **67 tests**, JaCoCo 94,6 % de líneas / 94,4 % de ramas (service 100 %) |
| `ms-vinculacion: mvnw test` | ✅ **59 tests**, JaCoCo 95,9 % de líneas / 96,2 % de ramas (service 100 %) |
| Kover (al agregarlo, mismos filtros que los finales) | **76,8 % de líneas / 64,2 % de ramas** de la lógica de la app. Sin tests: los ViewModels de Explorar, Inicio, Detalle, Novedades y Contacto, y `AppViewModel` |

## 2. Matriz de cumplimiento (corregida en la Fase 8)

> La primera versión (Fase 7) dedujo NF1, HU1 y HU2 del código. Esta versión usa los textos oficiales de
> `docs/requisitos/REQUERIMIENTOS.md`, y cada fila se volvió a comprobar en el emulador (2026-11-27). OK = verificado.

| Criterio | Dónde se cumple | Cómo se verificó | Estado |
|---|---|---|---|
| **IE 3.1.1** Pantallas, formularios y flujos sin errores | Onboarding, Inicio, Explorar, Detalle (+ sheet de integrante), Novedades, Contacto (+ formulario), Modo Feria / escáner | `assembleDebug`, lint sin errores, smoke test con adb y logcat sin `FATAL` | OK |
| **IE 3.1.2** Microservicios Spring Boot con BD activa | ms-catalogo (8081) y ms-vinculacion (8082) con MySQL 8.4, un usuario por servicio (B5) | 3 contenedores *healthy*, `/v3/api-docs` con `ErrorResponse` (B2), Postman 57/57 contra el backend real, `mvnw verify` | OK |
| **IE 3.1.3** CRUD completo desde la UI | Solicitudes (crear, listar, editar, eliminar) **idempotentes con `idCliente`** (A2); favoritos y escaneos sincronizados | Smoke test + access log; un timeout simulado tras guardar no deja duplicados (`IdempotenciaBackendRealTest` contra el backend real) | OK |
| **IE 3.1.4** API externa con Retrofit, integrada y sin interferir | Open-Meteo con su propio Retrofit y OkHttp; tarjeta en Inicio | MockWebServer con la respuesta real + tarjeta con datos en vivo en el emulador | OK |
| **IE 3.2.1** JUnit + MockK con cobertura ≥ 80 % | 192 tests JVM; Kover en `check` | `koverVerifyDebug`: 98,6 % de líneas / 87,8 % de ramas. Backend: JaCoCo ≥ 85 % | OK |
| **IE 3.3.1** APK release firmado con .jks | `keystore/cimuce-release.jks` (versionado) + `signingConfigs.release` en `app/build.gradle.kts` (keystore.properties o variables de entorno), R8 activo | `apksigner verify`: v2 y v3 OK, certificado SHA-256 `FB:38:4E…C6:5B` igual al de `keytool`; smoke test completo del APK release en el emulador (`docs/firma/FIRMA.md`) | OK |
| **IE 3.3.2** GitHub con commits técnicos | Conventional Commits en `main`, publicados en `origin/main` con el tag anotado `v1.0.0` | Fase 9: merge sin conflictos del README remoto (sin rebase ni force), prueba desde un clon limpio y push autorizado de `main` y `v1.0.0` | OK |
| **NF1** Kotlin nativo, optimizado para Android | 139 `.kt` / 0 `.java`, Compose, minSdk 26 | Conteo de fuentes; arranque en frío de 1,6–2,4 s (debug); R8 en release | OK |
| **NF2** Máximo 3 niveles (Inicio > Listado > Detalle) | Pestañas + Detalle; sheets y diálogos no suman niveles; la navegación cruzada reemplaza el detalle | Emulador: Detalle → sheet → otra iniciativa → BACK vuelve a Explorar | OK |
| **NF3** Solo datos ficticios, sin bases productivas | Seeds sintéticos, MySQL local, credenciales de desarrollo | Revisión del seed, del historial y de `docker-compose.yml` | OK |
| **HU1** Filtrar por categorías rápidas (constructora) | Chips de área en Explorar | Perfil Empresa: "Construcción Industrializada" → 7, "Sustentabilidad" → 6 | OK |
| **HU2** Ver integrantes y contactar (investigador) | Avatares → sheet del integrante → Contactar | Dr. Andrés Iturriaga, "Coinvestigador · Escuela de Ingeniería UC", 10 iniciativas → formulario precargado | OK |
| **F1** Buscar y filtrar con categorías rápidas | Explorar | 26 → 12 → 3 → 1 | OK |
| **F2** Detalle con título, imagen, descripción, año, estado e integrantes | `DetalleScreen` | Los 6 elementos visibles en el emulador | OK |
| **F3** Navegación cruzada proyecto ↔ integrantes | `SheetRelaciones` | Emulador + `DetalleViewModelTest` | OK |
| **F4** Contacto institucional al presionar colaborar | "Contactar →" y "Contactar" → formulario → DialogExito | POST 201 / PUT 200 / DELETE 204 | OK |
| Diferenciador: onboarding Matchmaking | `OnboardingScreen` + recomendados | Emulador + tests | OK |
| Diferenciador: navegación relacional (grafo) | Proyecto ↔ integrantes ↔ iniciativas | Emulador | OK |
| Diferenciador: Modo Feria con QR | CameraX + ML Kit + ingreso manual | `DecodificacionQrMlKitTest` + ingreso manual en el emulador | OK |
| Persistencia local Room | `CimuceDatabase` v3 (1→2→3) | `MigracionCimuceDatabaseTest`: 1→2, 2→3 y 1→3 | OK |

## 3. Contratos

- **DTOs ↔ `/v3/api-docs`**: un script compara los 12 DTOs de la app con los schemas OpenAPI de ambos servicios: nombres de campo, tipos (int64 ↔ `Long`), arreglos, mapas y requeridos ↔ no nulos en los requests. Resultado: **12/12 calzan campo por campo** y los 26 endpoints que declara Retrofit existen con el mismo verbo. `ErrorDto` se validó contra respuestas reales (400, 404, 405, JSON malformado): `{timestamp, status, error, mensaje, campos}`.
- **Postman**: la colección tiene **52 requests** (CLAUDE.md decía 51) y cubre las 26 operaciones de los dos `/v3/api-docs`, además de `/actuator/health`. No hay requests hacia rutas inexistentes, salvo las pruebas de error a propósito.
- Detalle (Bajo): `ErrorResponse` no aparece en OpenAPI (los `@RestControllerAdvice` no se documentan solos).

## 4. Hallazgos

Severidad: **Crítico** (dato perdido o expuesto, caída), **Alto** (falla visible o riesgo serio en la demo), **Medio** (defecto real con impacto acotado) y **Bajo** (recomendación).

### Crítico
Ninguno.

### Alto

**A1 — Latencia en frío de 10–11,6 s, por encima del timeout de 10 s de la app** · ✅ Corregido (`42d0205`)
- *Evidencia*: el access log tiene `POST /favoritos` en 11 538 ms y 4 GET simultáneos del catálogo en 11 397–11 643 ms (02:52:56Z), mientras `GET /favoritos` de ms-vinculacion tardaba 9 978 ms **en el mismo instante**. Hay **0** advertencias de Hikari en todo el log. Al simular conexiones caducadas (MySQL hace `KILL` de todo el pool), Hikari se recupera en **0,13–0,33 s**: el pool no era la causa. En el host había **41,9 de 43,5 GB comprometidos**, ~26 000 páginas/s, solo 0,5 GB libres y la VM de WSL con **490 MB residentes** para 1,25 GB de contenedores. Las JVM no tenían límite (`MaxRAMPercentage=75` de una VM de 7,6 GB). Con Gradle compilando en paralelo se reprodujeron 3,2–8,4 s.
- *Causa*: después de un rato inactivo, Windows pagina la memoria de la VM de WSL. La primera petición la trae de vuelta desde el disco en los dos servicios a la vez.
- *Impacto*: la app corta a los 10 s una escritura que el servidor sí termina. Así nació la carrera de D6.9 (el favorito duplicado lo rechazó el 409) y existe el riesgo A2.
- *Corrección*: huella acotada. `mem_limit` de 512m por microservicio y 640m para MySQL; JVM con `MaxRAMPercentage=60` (heap de 308 MB), Serial GC, `-Xss512k` y `ExitOnOutOfMemoryError`; MySQL con `innodb_buffer_pool_size=128M` y `performance_schema=OFF`. Total: 1 256 → **753 MB**. Hikari (perfil mysql) se endureció de todos modos: pool 2..5, `keepalive-time` 60 s, `max-lifetime` 15 min, `connection-timeout` 5 s y `validation-timeout` 2 s. En la app: connect 5 s, read y write 15 s, `callTimeout` 20 s (> peor caso del servidor ≈ 11 s).
- *Verificación*: tras **27 min de inactividad**, con el host todavía con 491 MB libres, los mismos 7 requests tardaron **0,17–0,32 s**. Antes tardaban 9,98–11,6 s.

| Medición | Peor tiempo |
|---|---|
| Antes, primera petición tras inactividad (log histórico) | 11,64 s |
| Antes, con Gradle compilando en paralelo | 8,39 s |
| Antes, con las conexiones del pool cerradas por MySQL | 0,33 s |
| Después, con las conexiones del pool cerradas por MySQL | 0,11 s |
| Después, tras 27 min de inactividad | **0,32 s** |

- *Pendiente (configuración del sistema, decide el usuario)*: limitar la VM de WSL (`%UserProfile%\.wslconfig` con `memory=4GB`) o liberar RAM (Android Studio + emulador + Gradle ocupan la mayor parte).

**A2 — `POST /solicitudes` no es idempotente: si un timeout ocurre después de que el servidor guardó, el reintento crea un duplicado** · ✅ Corregido en la Fase 8 (`6e19de0`, con tu aprobación)
- *Evidencia*: `VinculacionRepositoryImpl.empujarSolicitudes`: si `crearSolicitud` lanza `IOException` (timeout de lectura), la fila sigue `PENDIENTE_CREAR`, y la próxima pasada vuelve a hacer `POST`. El servidor ya la había creado, así que el pull trae las dos. Con los favoritos esto no pasa gracias al 409 (D6.9), pero con las solicitudes no hay restricción única.
- *Impacto*: una solicitud duplicada en "Mis solicitudes" y en el backend.
- *Mitigación aplicada*: A1 deja el peor caso del servidor (~11 s) bajo el timeout de lectura de la app (15 s).
- *Corrección (Fase 8)*: campo opcional `idCliente` (UUID generado al crear la fila local, Room v3) en `SolicitudRequest`/`Response`, con índice único `(dispositivo_id, id_cliente)`. Un `POST` repetido devuelve la existente con 200 (la primera vez, 201); sin `idCliente` todo funciona como antes. Si el usuario editó entre el POST perdido y el reintento, la app enlaza la fila y envía la edición como PUT.
- *Verificación*: `IdempotenciaBackendRealTest` (proxy delante del ms-vinculacion real que pierde la respuesta del primer POST): 2 POST (201 y 200), **1 sola solicitud** en el backend y la fila local SINCRONIZADA. También con `curl` contra MySQL (201 → 200 → 200, mismo `idSolicitud`) y en la carpeta "Idempotencia" de Postman.

### Medio

**M1 — Respaldo automático del `dispositivoId` y de datos personales** · ✅ Corregido (`59bbe61`)
- *Evidencia*: `allowBackup="true"`, con `backup_rules.xml` y `data_extraction_rules.xml` de plantilla (vacías = se respalda todo).
- *Impacto*: al restaurar en otro teléfono se copia `dispositivo_id` (DataStore), y los dos dispositivos verían y editarían las mismas solicitudes. Además, `cimuce.db` (nombre, organización y email de las solicitudes) quedaría en la nube.
- *Corrección*: `allowBackup="false"` y exclusión explícita de todos los dominios en cloud-backup, device-transfer y full-backup (API 26–30). El catálogo y el clima se vuelven a descargar solos.

**M2 — CameraX podía quedar vinculada después de cerrar el escáner** · ✅ Corregido (`0c58e51`)
- *Evidencia*: `VistaCamaraQr` registra el listener de `ProcessCameraProvider.getInstance()` sin revisar si el efecto ya se había desechado. Si el diálogo se cierra antes de que llegue el proveedor (primer uso, dispositivo lento), `vincular()` se ejecuta igual y la cámara queda abierta sin dueño. Además, `futuro.get()` sin `try` cierra la app si CameraX falla al iniciar.
- *Corrección*: un flag `desechado` (se marca en `onDispose`, y lo revisan el listener y `vincular()`), y `futuro.get()` en un `try` que muestra el aviso de ingreso manual.

**M3 — La migración Room v1→v2 no tenía prueba automatizada** · ✅ Corregido (`0c58e51`)
- *Corrección*: `MigracionCimuceDatabaseTest` (`MigrationTestHelper`, `room-testing` 2.8.5). Crea una base v1 con una solicitud y un favorito, migra a v2 validando el esquema contra `2.json` y comprueba que no se pierde nada y que `errorSync = NULL` y `camposError = '{}'`.

**M4 — Lógica sin pruebas: 6 ViewModels y 76,8 % de cobertura** · ✅ Corregido (Fase 7B, `3c9ae68`)
- 187 tests (antes 94); 98,6 % de líneas y 87,8 % de ramas. Ver `docs/COBERTURA.md`.

### Bajo (recomendaciones; se corrigieron solo los marcados)

| # | Hallazgo | Recomendación |
|---|---|---|
| B1 | ✅ Código muerto: `observarProyectoConIntegrantes`/`ProyectoConIntegrantes`, `observarPorTipo`, `SolicitudDao.obtenerPorRemoteId`, `Resultado.map` | Eliminados (`bfa801a`) |
| B2 | ✅ (Fase 8) `ErrorResponse` no estaba documentado en OpenAPI | `@ApiResponse(responseCode="400", content=@Content(schema=@Schema(implementation=ErrorResponse.class)))` o un `OpenApiCustomizer` global |
| B3 | Swagger UI y `/v3/api-docs` activos también en el perfil `mysql` | Si se despliega fuera del laboratorio: `springdoc.api-docs.enabled=false` en ese perfil |
| B4 | El `dispositivoId` (seudónimo, no es un dato personal) aparece en URLs del access log de Tomcat y del logging BASIC de OkHttp (solo en debug), y en el mensaje de violación de integridad (`Duplicate entry '<uuid>-3'`) | Enmascarar la query en el access log y registrar solo la restricción violada |
| B5 | ✅ (Fase 8) Un solo usuario MySQL (`cimuce`) con `ALL` sobre `catalogo_db` y `vinculacion_db` | Un usuario por microservicio, cada uno solo con su base (mínimo privilegio) |
| B6 | ✅ (Fase 8) Plantillas `ExampleUnitTest` y `ExampleInstrumentedTest` sin valor | Eliminarlas (no se borraron: no se crearon en esta sesión) |
| B7 | ✅ (Fase 8, el `ModifierParameter`) Lint: `ModifierParameter` en `EstadosCarga.kt:86` y 22 sugerencias de versiones | Reordenar el parámetro; las versiones no se suben a propósito (D3.1, D6.1) |
| B8 | ✅ (Fase 8B) Release sin R8 (`optimization.enable = false`) → ahora `isMinifyEnabled` + `isShrinkResources` y reglas en `keepRules/rules.keep` | Activar minify + shrink en la Fase 8 (las reglas de kotlinx.serialization y Retrofit vienen en sus AAR) |
| B9 | El cleartext a 10.0.2.2/localhost/`api.host` también llega a release | Necesario para la demo con backend local; en un despliegue real, HTTPS y sacar el `domain-config` del release |
| B10 | Sin escaneo automático de dependencias vulnerables | Dependabot u OWASP dependency-check en CI. Las versiones actuales (Boot 3.5.16, springdoc 2.10.1, OkHttp 4.12, Retrofit 3) no tienen CVE evidentes conocidos |
| B11 | `main` diverge de `origin/main` (README subido desde la web) | `git pull --no-rebase origin main` (merge sin conflictos esperados) antes del push de la Fase 9 |

### Revisados sin hallazgos
- **Secretos**: en todo el historial (`git log -p --all`) no hay contraseñas, tokens ni API keys reales. Solo están las credenciales de desarrollo documentadas (`cimuce_dev`, D2.1) y `MYSQL_RANDOM_ROOT_PASSWORD`. `.gitignore` excluye `local.properties`, `keystore.properties`, `.env`, `*.db` y `data/`, y no excluye `*.jks` (a propósito).
- **Red**: `network_security_config` generado (cleartext solo para 10.0.2.2, localhost y `api.host`; base-config sin cleartext). El logging HTTP está solo en `src/debug` (`debugImplementation`); Open-Meteo usa HTTPS.
- **Manifest** (revisado sobre el manifest *mergeado*): el único componente propio exportado es `MainActivity` (LAUNCHER). Los exportados de WorkManager y profileinstaller están protegidos con `BIND_JOB_SERVICE` y `DUMP` (permisos de sistema). `PreviewActivity` y `ComponentActivity` solo existen en debug (`ui-tooling` y `ui-test-manifest` son `debugImplementation`). Permisos propios: `INTERNET`, `ACCESS_NETWORK_STATE` y `CAMERA` (con `camera.any required=false`), todos justificados. WorkManager agrega `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED` y `FOREGROUND_SERVICE`.
- **Validación de entrada**: Bean Validation y `@ValorEnum` en el backend; `ValidadorSolicitud` en la app con las mismas reglas (D5.0); `QrParser`.
- **Errores del backend**: sin stacktrace (`include-stacktrace: never`, `include-message: never`) y JSON uniforme también en 405, 415 y con JSON malformado. `/actuator/env` → 404 (solo `health` e `info`).
- **H2 y contenedores**: `/h2-console` → 404 en el perfil mysql (solo existe en h2). Los contenedores corren como `cimuce` (no root) y MySQL como uid 999.
- **Coroutines**: Room y Retrofit son main-safe y los mapeos van con `flowOn(io)`. No hay `runBlocking`, `GlobalScope` ni `Thread.sleep`. `CancellationException` se relanza en `llamar`. Los `Mutex` evitan refrescos y sincronizaciones simultáneos.
- **Fugas**: el callback de conectividad vive con la app (`scopeApp`); `callbackFlow` lo desregistra en `awaitClose`. La cámara se libera en `ON_PAUSE` y en `onDispose` (`dumpsys media.camera`, D6.5). Los collectors están en `viewModelScope` o `LaunchedEffect`.
- **WorkManager**: trabajo único KEEP, CONNECTED, backoff exponencial; `retry` solo ante SIN_CONEXION o SERVIDOR (`SincronizacionWorkerTest`).

## 5. Commits de esta fase

| Commit | Contenido |
|---|---|
| `42d0205` fix(audit) | A1: memoria de JVM y MySQL, Hikari y timeouts de la app |
| `59bbe61` fix(audit) | M1: sin respaldo del dispositivoId ni de las solicitudes |
| `0c58e51` fix(audit) | M2 y M3: carrera de CameraX y test de migración de Room |
| `bfa801a` fix(audit) | B1: código muerto |
| `0d69ac5` chore(coverage) | Kover con regla de 80 % |
| `3c9ae68` test(app) | 93 tests nuevos |
| `daccfb2` chore(coverage) | JaCoCo del backend a 85 % |

## 6. Regresión final

Todo en verde: `./gradlew clean check connectedDebugAndroidTest` (187 JVM + 3 instrumentados, Kover OK, lint sin errores), `mvnw verify` en los dos servicios (67 + 59) y smoke test en el emulador con CRUD real contra el backend y logcat sin `FATAL`. El detalle está en `docs/COBERTURA.md`, sección "Regresión final".

## 7. Fase 8A — cierre de hallazgos y observaciones

| Hallazgo | Corrección | Verificación |
|---|---|---|
| A2 | `idCliente` + índice único + Room v3 (ver arriba) | Test de punta a punta contra el backend real, `curl`, Postman 57/57 |
| B2 | `ErrorResponseOpenApiCustomizer` en ambos servicios: schema `ErrorResponse` y respuestas 400/404/409/500 (+503 en las escrituras de ms-vinculacion) | `ErrorResponseOpenApiCustomizerTest` lee `/v3/api-docs` |
| B5 | Usuarios `cimuce_catalogo` → `catalogo_db` y `cimuce_vinculacion` → `vinculacion_db`; volumen recreado | `SHOW GRANTS`, y cada usuario recibe `ERROR 1142` al leer la base del otro |
| B6 | Plantillas eliminadas | Los borrados quedaron en el commit `6e19de0` (feat) y no en `d01fdc9` (fix), porque ya estaban en el índice; no se reescribió el historial |
| B7 | `ListaCargando(modifier, cantidad)` | Lint: 23 advertencias, ninguna `ModifierParameter` |

**Observación: ANR "Application does not have a focused window" en el emulador.** Durante la verificación aparecieron dos ANR: uno en el primer arranque y otro al volver de Detalle a Explorar después de cerrar un bottom sheet. En los logs, WindowManager informaba una ventana enfocada mientras InputDispatcher no veía ninguna (`Waiting because no window has focus`). Al mismo tiempo, Google Play Services (`com.google.android.gms`) también registraba ANR y SystemUI saltaba frames. El emulador llevaba 23 h 34 min encendido en un host sin RAM libre (D7.1). Después de reiniciar el emulador, la misma secuencia (Detalle → integrante → Contactar → BACK → BACK) se repitió 3 veces sin ningún ANR, con el foco pasando bien sheet → formulario → actividad. Conclusión: es un problema del emulador degradado, no de la app. Recomendación para la demo: reiniciar el emulador antes de presentar.
