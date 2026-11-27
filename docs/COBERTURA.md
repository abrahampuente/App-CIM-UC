# Reporte de cobertura y pruebas — CIM UC Explora (Fase 7B, IE 3.2.1)

Generado el 2026-11-27 (reportes regenerados al cierre de la Fase 8). Los reportes completos (HTML navegable + XML) están en:

| Módulo | HTML | XML |
|---|---|---|
| App Android (Kover) | [`cobertura/app/html/index.html`](cobertura/app/html/index.html) | [`cobertura/app/kover.xml`](cobertura/app/kover.xml) |
| ms-catalogo (JaCoCo) | [`cobertura/ms-catalogo/html/index.html`](cobertura/ms-catalogo/html/index.html) | [`cobertura/ms-catalogo/jacoco.xml`](cobertura/ms-catalogo/jacoco.xml) |
| ms-vinculacion (JaCoCo) | [`cobertura/ms-vinculacion/html/index.html`](cobertura/ms-vinculacion/html/index.html) | [`cobertura/ms-vinculacion/jacoco.xml`](cobertura/ms-vinculacion/jacoco.xml) |

## Resumen

| Módulo | Tests | Líneas antes | Líneas después | Ramas antes | Ramas después | Regla (falla el build si no se cumple) |
|---|---|---|---|---|---|---|
| App Android (lógica filtrada) | **192** JVM + **4** instrumentados (antes 94 + 2) | 76,8 % | **98,6 %** (1460/1481) | 64,2 % | **87,8 %** (571/650) | Kover: ≥ 80 % de líneas (`koverVerifyDebug`, corre con `./gradlew check`) |
| ms-catalogo | **68** | 94,6 % | **94,5 %** (394/417) | 94,4 % | **93,0 %** (80/86) | JaCoCo: ≥ 85 % de líneas en `service` y en el módulo; ≥ 80 % de ramas en el módulo (antes ≥ 80 % solo en `service`) |
| ms-vinculacion | **68** | 95,9 % | **96,5 %** (327/339) | 96,2 % | **94,0 %** (47/50) | Ídem |

La capa `service` tiene 100 % de líneas en los dos microservicios (97,8 % y 100 % de ramas).
Total: **328 tests unitarios** (192 + 68 + 68) y **4 instrumentados**, todos en verde.

> Actualizado en la Fase 8: idempotencia (`idCliente`), migración Room v3 y documentación OpenAPI de errores. La columna "antes" es la línea base de la Fase 7; la tabla por paquete de más abajo es de la Fase 7.

### App: cobertura por paquete

| Paquete | Líneas | Ramas |
|---|---|---|
| `ui` (AppViewModel, UiState) | 100,0 % (37/37) | 100,0 % (2/2) |
| `ui.screens.explorar` | 100,0 % (41/41) | 95,0 % (19/20) |
| `ui.screens.inicio` (InicioViewModel, ClimaViewModel) | 100,0 % (58/58) | 86,4 % (19/22) |
| `ui.screens.detalle` | 100,0 % (22/22) | 100,0 % (10/10) |
| `ui.screens.novedades` | 100,0 % (14/14) | 90,0 % (9/10) |
| `ui.screens.contacto` | 100,0 % (36/36) | 75,0 % (3/4) |
| `ui.screens.solicitud` (formulario + validador) | 97,0 % (130/134) | 88,1 % (74/84) |
| `ui.screens.escaner` (máquina de estados) | 98,3 % (59/60) | 83,3 % (35/42) |
| `data.repository` | 99,2 % (120/121) | 93,0 % (53/57) |
| `data.sync` (motor de sincronización + Worker) | 97,8 % (218/223) | 83,7 % (144/172) |
| `data.remote` (Resultado, LlamadaSegura, ClienteRed) | 98,1 % (51/52) | 81,1 % (30/37) |
| `data.remote.externo` (ClienteOpenMeteo) | 100,0 % (20/20) | — |
| `data.clima` | 94,5 % (52/55) | 76,7 % (23/30) |
| `data.mapper` | 100,0 % (112/112) | 97,5 % (39/40) |
| `data.prefs` | 86,4 % (19/22) | 75,0 % (9/12) |
| `data.local` / `data.local.dao` / `data.local.entity` | 87,5 % / 90,0 % / 100,0 % | 100,0 % / — / — |
| `data.seed` | 100,0 % (254/254) | 96,9 % (31/32) |
| `data.model`, `data.util` | 100,0 % | 100,0 % |
| `domain.clima` (CHE, códigos WMO) | 100,0 % (55/55) | 100,0 % (32/32) |
| `domain.qr` (QrParser) | 100,0 % (4/4) | 80,0 % (8/10) |

## Qué cubren los tests nuevos (Fase 7B)

| Archivo | Qué verifica |
|---|---|
| `ExplorarViewModelTest` | Argumentos de navegación, filtros tipo/área/texto, guardado en `SavedStateHandle`, limpiar, Cargando/Error/Éxito vacío, banner con caché y pull-to-refresh |
| `InicioViewModelTest` | Conteos, novedad destacada, recientes, recomendados según el perfil, Cargando/Error y pull-to-refresh |
| `DetalleViewModelTest` | Éxito, equipo ordenado, iniciativas por integrante (sheet relacional), id inexistente o ausente y espera del primer refresco |
| `NovedadesViewModelTest` | Estados, expandir/contraer y refresco |
| `ContactoViewModelTest` | Títulos de proyecto, "Deshacer" de 5 s en tiempo virtual, eliminación en `onCleared`, avisos del motor y pull-to-refresh |
| `AppViewModelTest` | Sesión SinPerfil → ConPerfil, refresco y sync al abrir, orden de "Mis guardados" y ♡ (Room primero, luego sync) |
| `VinculacionRepositoryImplTest` (+10) | PUT 200/400/404, DELETE 204/500, favoritos 404/204/500, escaneo 503, fallo del pull y solicitud inexistente |
| `CatalogoRepositoryFlowsTest` | Flows de Room → dominio, parámetros al DAO, orden por id y QR con tipo desconocido |
| `ClienteRedTest` | Timeouts coherentes con el backend, campos desconocidos, nulls omitidos en el JSON, error uniforme, 204 y JSON inválido (MockWebServer) |
| `ClienteOpenMeteoTest` | HTTPS, timeouts y parseo de la respuesta real con el Retrofit de la app |
| `DataStorePreferenciasTest` / `CacheClimaDataStoreTest` | Perfil, UUID creado una sola vez (también con llamadas concurrentes), valores desconocidos y caché por ciudad |
| `ConvertersYDaoTest` | TypeConverters (perfiles y mapa JSON) y orden de `reemplazarCatalogo` (FK) |
| `MappersTest` | DTO/Entity/Dominio en ambos sentidos, valores de respaldo, imágenes y `aRequest` sin estado |
| `CodigosClimaTest`, `SeedLocalTest`, `SincronizacionWorkerTest` | Tabla WMO completa, invariantes del seed (26/8/4, QR) y retry/success del Worker |
| `MigracionCimuceDatabaseTest` (instrumentado) | Migración real de Room v1 → v2 sin pérdida de datos |

Herramientas: JUnit 4, MockK 1.14.12, kotlinx-coroutines-test 1.10.2 (`MainDispatcherRule`), Turbine 1.2.1 y MockWebServer 4.12.0. No hay `Thread.sleep`: los tiempos (como el "Deshacer" de 5 s) avanzan en tiempo virtual.
**Estabilidad**: la suite se corrió **3 veces seguidas** (`testDebugUnitTest --rerun`): 187/187 en las tres.

## Exclusiones de la app y su motivo

| Exclusión | Motivo |
|---|---|
| Funciones `@Composable` y `@Preview`; `ui.theme`, `ui.components`, `ui.navigation`; archivos `*ScreenKt*`, `*SheetKt*`, `*DialogKt*`, `SheetRelacionesKt`, `TarjetaClimaKt`, `ModoFeriaKt`, `CimUcAppKt`, `ComposableSingletons` | UI declarativa sin lógica de negocio: se valida en el emulador (smoke test). Las decisiones que muestra viven en los ViewModels, que sí se miden |
| `ui.screens.escaner.camara` | CameraX + ML Kit necesitan una cámara real. La decodificación real la cubre `DecodificacionQrMlKitTest` (instrumentado) |
| `MainActivity`, `CimuceApplication`, `di.*` (AppContainer), `AppViewModelProvider` | Arranque y cableado de la DI manual, sin lógica propia |
| `MonitorConexionAndroid`, `ProgramadorWorkManager`, `TransaccionadorRoom`, `CimuceDatabase`, `InterceptoresRed` | Envoltorios que solo delegan en Android (ConnectivityManager, WorkManager, Room.databaseBuilder, logging). Su lógica de decisión está en clases probadas, y la migración la cubre un test instrumentado |
| `data.remote.dto`, `data.remote.externo.*Dto*` | DTOs `@Serializable` sin lógica; su parseo se prueba con MockWebServer |
| `*_Impl*`, `*$$serializer`, `*.BuildConfig` | Código generado (Room, kotlinx.serialization, AGP) |

En el backend no se excluye nada; las reglas se aplican al módulo completo y al paquete `service`.

## Cómo reproducirlo

```powershell
# App: tests JVM + reporte + verificación (≥ 80 %)
./gradlew testDebugUnitTest koverHtmlReportDebug koverXmlReportDebug koverVerifyDebug
# Todo lo de la app (lint + tests + Kover) y los instrumentados (emulador encendido)
./gradlew clean check connectedDebugAndroidTest
```

```powershell
# Backend (JDK 21): tests + JaCoCo + reglas
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"; cd backend/ms-catalogo; ./mvnw verify
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"; cd backend/ms-vinculacion; ./mvnw verify
```

Los reportes quedan en `app/build/reports/kover/` y `backend/ms-*/target/site/jacoco/`.

## Regresión final (2026-11-27)

| Verificación | Resultado |
|---|---|
| `./gradlew clean check connectedDebugAndroidTest koverHtmlReportDebug koverXmlReportDebug` | ✅ BUILD SUCCESSFUL. 187/187 JVM, 3/3 instrumentados, `koverVerifyDebug` y `koverVerify` OK. Lint: 0 errores (24 advertencias, las mismas de la línea base). Sin advertencias del compilador Kotlin |
| `ms-catalogo: mvnw verify` | ✅ 67/67, "All coverage checks have been met" |
| `ms-vinculacion: mvnw verify` | ✅ 59/59, "All coverage checks have been met" |
| Smoke test en el emulador (adb + uiautomator) | ✅ Onboarding (Academia) → Inicio con clima en vivo (Santiago 18,1 °C, 75 %, CHE 14,5 % Moderado) → Explorar (26 → Proyectos 12 → Ingeniería Estructural 3 → "uniones" 1) → Detalle → sheet de integrante (10 iniciativas) → Contactar → **crear** (201), **editar** (PUT 200) y **eliminar** (DELETE 204, tras el Deshacer de 5 s) → Modo Feria: ingreso manual `CIMUC-P-004` → "¡Proyecto guardado!" (POST escaneo 201 + favorito) → ♡ quitar/agregar (DELETE 204 / POST 201) |
| logcat | ✅ 0 `FATAL`; el buffer `crash` está vacío |
| Contenedores | ✅ Siguen corriendo (`cimuce-mysql`, `cimuce-ms-catalogo`, `cimuce-ms-vinculacion`, todos *healthy*) |
