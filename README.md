# CIM UC Explora

![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Android](https://img.shields.io/badge/Android-minSdk%2026%20%C2%B7%20targetSdk%2037-3DDC84?logo=android&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.16-6DB33F?logo=springboot&logoColor=white)
![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8.4-4479A1?logo=mysql&logoColor=white)
![Cobertura app](https://img.shields.io/badge/cobertura%20app-98.6%25%20l%C3%ADneas-brightgreen)
![Cobertura backend](https://img.shields.io/badge/cobertura%20backend-%E2%89%A594%25%20l%C3%ADneas-brightgreen)
![Versión](https://img.shields.io/badge/versi%C3%B3n-1.0.0-blue)

> Badges estáticos (shields.io sin integración de CI): muestran los valores medidos en la entrega.

## 1. Nombre del proyecto

**CIM UC Explora**: app Android con dos microservicios Spring Boot para explorar los proyectos, capacidades de I+D
y publicaciones de un centro de innovación en madera y conectar con su equipo.

**Contexto.** El proyecto está inspirado en el **Centro UC de Innovación en Madera (CIM UC)**. Es un **MVP de
exploración y vinculación**: una empresa, la academia o el sector público encuentran investigaciones afines a su
perfil, ven quién las lidera y envían una solicitud de colaboración. En ferias, el **Modo Feria** permite escanear el
QR de un stand. Todos los contenidos, nombres y datos de contacto son **ficticios o sintéticos** (NF3) y no
representan información oficial del CIM UC.

Asignatura DSY1105 (Duoc UC), Evaluación Parcial 4.

## 2. Integrantes

| Nombre | GitHub | Rol y aportes principales |
|---|---|---|
| Abraham Puente | [@abrahampuente](https://github.com/abrahampuente) | Proyecto individual: diseño y desarrollo de la app Android (Compose, MVVM, Room offline-first, CameraX + ML Kit), los microservicios Spring Boot (ms-catalogo y ms-vinculacion), Docker/MySQL, pruebas y cobertura, firma del APK y documentación |

## 3. Funcionalidades

### Por pantalla

| Pantalla | Qué hace | Requerimientos |
|---|---|---|
| **Onboarding "Matchmaking"** | El usuario elige su perfil (Empresa, Academia o Sector Público) y la app personaliza sus recomendaciones. Se guarda en DataStore y se puede cambiar desde Contacto | Diferenciador |
| **Inicio** | Recomendados para el perfil, categorías con conteos, novedad destacada, proyectos recientes, buscador y la tarjeta **"Condiciones para la madera hoy"** (Open-Meteo + índice CHE). Desde aquí se abre el Modo Feria | F1, IE 3.1.4 |
| **Explorar** | Catálogo con **categorías rápidas**: chips por tipo (Proyectos, Capacidades I+D, Publicaciones) y por área (Ingeniería Estructural, Construcción Industrializada, Sustentabilidad, Normalización), combinables con una búsqueda que ignora tildes y mayúsculas | **F1, HU1** |
| **Detalle** | Imagen, título, área, año, estado, descripción e **integrantes asociados** (avatares). Botón ♡ (favorito) y CTA **"Contactar →"** | **F2, F4** |
| **Sheet del integrante** | Al tocar un avatar se abre un *bottom sheet* con el perfil (nombre completo, rol y organización), sus otras iniciativas (navegación cruzada) y un botón **Contactar** con el formulario precargado | **F3, HU2** |
| **Formulario de solicitud** | Nombre, organización, email, perfil, proyecto relacionado y mensaje, validados igual que en el backend. Confirma con un diálogo de éxito; sin conexión queda guardada y se envía sola al volver la red | **F4**, IE 3.1.3 |
| **Contacto** | Datos del centro y **"Mis solicitudes"**: listar, editar y eliminar (con "Deshacer" de 5 s), con chip de estado (Pendiente, En revisión, Respondida) y de sincronización. "Mis guardados" muestra los favoritos | **F4**, IE 3.1.3 |
| **Novedades** | Noticias del centro con resumen expandible | — |
| **Modo Feria** | **Escáner QR real** (CameraX + ML Kit, funciona sin conexión) con permiso explicado, linterna e ingreso manual del código. Guarda el proyecto en favoritos y registra el escaneo en ms-vinculacion | Diferenciador |

### Requerimientos cubiertos

Cada requerimiento se verificó en la app con evidencia concreta: [`docs/requisitos/REQUERIMIENTOS.md`](docs/requisitos/REQUERIMIENTOS.md).

- **F1** Buscar y filtrar con categorías rápidas · **F2** Detalle completo · **F3** Navegación cruzada proyecto ↔ integrantes · **F4** Contacto institucional desde el botón de colaboración.
- **NF1** Kotlin nativo (139 archivos `.kt`, 0 `.java`), Compose, APK optimizado con R8 · **NF2** Máximo 3 niveles (Inicio > Listado > Detalle): los sheets y diálogos no suman niveles, y la navegación cruzada reemplaza el detalle · **NF3** Solo datos sintéticos, sin bases productivas.
- **HU1** (empresa constructora): chips "Construcción Industrializada" (7 resultados) y "Sustentabilidad" (6) · **HU2** (investigador): avatares → perfil del integrante → Contactar.

### Diferenciadores

- **Matchmaking**: el perfil del onboarding define los recomendados.
- **Navegación relacional (grafo)**: proyecto ↔ integrantes ↔ iniciativas, sin agregar niveles de navegación.
- **Modo Feria con QR real**: CameraX + ML Kit con el modelo incluido en el APK (sin Play Services ni internet).
- **Offline-first**: la UI lee de Room, las escrituras van primero a Room y WorkManager las sincroniza. El `POST` de solicitudes es **idempotente** (`idCliente`), así que un reintento después de un timeout no crea duplicados. Si no hay backend la primera vez, se carga un seed local: la app nunca queda vacía.

## 4. Endpoints utilizados

Base: `/api/v1`. La documentación interactiva está en **Swagger UI**: <http://localhost:8081/swagger-ui.html>
(ms-catalogo) y <http://localhost:8082/swagger-ui.html> (ms-vinculacion), y el contrato en `/v3/api-docs`.
Colección Postman (57 requests en 6 carpetas, con tests): [`backend/postman/CIMUCE.postman_collection.json`](backend/postman/CIMUCE.postman_collection.json)
+ environment [`CIMUCE.postman_environment.json`](backend/postman/CIMUCE.postman_environment.json).

### ms-catalogo (puerto 8081)

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/proyectos?tipo=&area=&q=` | Catálogo con filtros combinables (sin distinguir tildes ni mayúsculas) |
| GET | `/proyectos/{id}` | Un ítem por id |
| POST | `/proyectos` | Crea un ítem (201 + `Location`) |
| PUT | `/proyectos/{id}` | Reemplaza un ítem |
| DELETE | `/proyectos/{id}` | Elimina un ítem y sus relaciones (204) |
| GET | `/proyectos/{id}/integrantes` | Equipo de un ítem, en orden |
| GET | `/proyectos/recomendados?perfil=` | Ítems afines a un perfil (`EMPRESA`, `ACADEMIA`, `SECTOR_PUBLICO`) |
| GET | `/proyectos/qr/{codigoQr}` | Resuelve un QR de la feria (`CIMUC-P-001`) a su proyecto |
| GET | `/proyectos-integrantes` | Todas las relaciones con su orden: la app refresca el catálogo completo con 4 GET |
| GET | `/integrantes` | Lista de integrantes |
| GET | `/integrantes/{id}` | Un integrante |
| GET | `/integrantes/{id}/proyectos` | Ítems en que participa un integrante |
| GET | `/novedades` | Novedades del centro |

### ms-vinculacion (puerto 8082)

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/solicitudes` | Crea una solicitud (PENDIENTE). Valida `idProyecto` contra ms-catalogo. **Idempotente con `idCliente`**: la primera vez 201, un reintento 200 con la misma |
| GET | `/solicitudes?dispositivoId=` | Solicitudes de un dispositivo |
| GET | `/solicitudes/{id}` | Una solicitud |
| PUT | `/solicitudes/{id}` | Edita los datos (409 si ya está RESPONDIDA) |
| PATCH | `/solicitudes/{id}/estado` | Cambia solo el estado (uso del centro; la app nunca lo envía) |
| DELETE | `/solicitudes/{id}` | Elimina una solicitud (204) |
| GET | `/favoritos?dispositivoId=` | Favoritos de un dispositivo |
| POST | `/favoritos` | Agrega un favorito (404 si el proyecto no existe, 409 si ya estaba) |
| GET | `/favoritos/{dispositivoId}/{idProyecto}` | ¿Es favorito? (404 si no) |
| DELETE | `/favoritos/{dispositivoId}/{idProyecto}` | Quita un favorito (204) |
| POST | `/escaneos` | Registra un escaneo QR y agrega el proyecto a favoritos si faltaba |
| GET | `/escaneos?dispositivoId=` | Historial de escaneos del dispositivo |
| GET | `/escaneos/{id}` | Un escaneo |

No hay login: cada instalación genera un `dispositivoId` (UUID) que identifica sus solicitudes, favoritos y escaneos.

### API externa: Open-Meteo (sin API key)

| Método | URL | Datos que usa la app |
|---|---|---|
| GET | `https://api.open-meteo.com/v1/forecast?latitude=-33.45&longitude=-70.67&current=temperature_2m,relative_humidity_2m,weather_code&hourly=relative_humidity_2m,temperature_2m&forecast_hours=12&timezone=America/Santiago` | Temperatura y humedad actuales, código WMO del tiempo y humedad de las próximas 12 horas. Con eso la app calcula el **CHE** (contenido de humedad de equilibrio de la madera, fórmula de Hailwood–Horrobin del USDA *Wood Handbook*) y lo clasifica como Óptimo (< 12 %), Moderado (12–16 %) o Alta (> 16 %) |

Usa su propio cliente Retrofit, timeouts y caché, separado de los microservicios: si el backend está caído, el clima
sigue funcionando, y viceversa. La latitud y la longitud cambian según la ciudad elegida (Santiago, Concepción, Temuco, Valdivia).

### Formato de error uniforme (ambos servicios)

```json
{
  "timestamp": "2026-11-27T00:19:05.763-03:00",
  "status": 400,
  "error": "Bad Request",
  "mensaje": "La solicitud tiene campos inválidos",
  "campos": { "email": "debe ser un email válido" }
}
```

`campos` siempre está presente (vacío si no aplica). Nunca se incluye el stacktrace. El esquema `ErrorResponse` está
documentado en `/v3/api-docs` para los códigos 400, 404, 409, 500 y 503.

## 5. Pasos para ejecutar

### Requisitos

- **JDK 21** (backend). Debe estar en el `PATH` o en `JAVA_HOME`. No hace falta instalar Maven: cada microservicio trae Maven Wrapper (`mvnw`).
- **Android Studio** compatible con AGP 9.4 y `compileSdk 37` (Gradle usa el JDK que trae Android Studio), y un emulador o celular con Android 8.0 (API 26) o superior.
- **Docker Desktop** (opcional): solo para el modo MySQL. Sin Docker, el backend corre con H2 en archivo.
- Los comandos de abajo son para **PowerShell** desde la raíz del repositorio. En Git Bash, usa los `.sh` equivalentes.

```powershell
git clone https://github.com/abrahampuente/App-CIM-UC.git
```

```powershell
cd App-CIM-UC
```

### Backend, opción A: H2 (sin Docker, recomendado para el laboratorio)

Compila los dos microservicios (la primera vez descarga dependencias), los levanta en 8081 y 8082 y espera a que
respondan. Los logs quedan en `backend/logs/`.

```powershell
backend\scripts\start-h2.bat
```

```powershell
backend\scripts\stop.bat
```

### Backend, opción B: Docker + MySQL 8

Usa las credenciales de desarrollo de [`backend/.env.example`](backend/.env.example) (si no existe `backend/.env`, el
script lo crea a partir del ejemplo). Hay un usuario MySQL por microservicio, cada uno con acceso solo a su base.

```powershell
backend\scripts\start-docker.bat
```

```powershell
backend\scripts\stop.bat
```

Comprobación rápida (los dos modos):

```powershell
curl.exe http://localhost:8081/api/v1/proyectos/1
```

### App en el emulador

**Primero, la ruta del Android SDK.** Gradle la lee de `local.properties` (en la raíz; no se versiona). Android
Studio crea ese archivo solo al abrir el proyecto. Si vas a compilar por terminal sin haberlo abierto antes, créalo
así (ruta por defecto del SDK en Windows) o define la variable de entorno `ANDROID_HOME`:

```powershell
"sdk.dir=$($env:LOCALAPPDATA -replace '\\','/')/Android/Sdk" | Set-Content -Encoding ascii local.properties
```

El emulador llega al PC a través de `10.0.2.2`, que es la URL por defecto. Abre el proyecto en Android Studio y ejecuta
la configuración **app** (▶), o instala por terminal:

```powershell
./gradlew installDebug
```

### App en un celular físico

1. El celular y el PC deben estar en la misma red Wi-Fi, y el firewall de Windows debe permitir los puertos 8081 y 8082.
2. Agrega la IP del PC al mismo `local.properties`, en una línea nueva: `api.host=192.168.1.50` (por ejemplo, `Add-Content local.properties "api.host=192.168.1.50"`)
3. Vuelve a compilar e instalar (`./gradlew installDebug`). La IP queda en `BuildConfig`, y `network_security_config`
   permite HTTP solo para `10.0.2.2`, `localhost` y esa IP.

### Pruebas y cobertura

```powershell
./gradlew testDebugUnitTest koverVerifyDebug koverHtmlReportDebug
```

```powershell
./gradlew check
```

```powershell
./gradlew connectedDebugAndroidTest
```

> **Antes de `mvnw verify`, detén el backend H2** (`backend\scripts\stop.bat`): `verify` vuelve a empaquetar el jar
> en `target/`, y Windows no deja reemplazar el jar que está en ejecución (*"Unable to rename … ms-catalogo-1.0.0.jar"*).
> Con el backend en Docker no hace falta, porque los contenedores tienen su propia copia.

```powershell
cd backend/ms-catalogo; ./mvnw verify; cd ../..
```

```powershell
cd backend/ms-vinculacion; ./mvnw verify; cd ../..
```

- El reporte de Kover queda en `app/build/reports/kover/htmlDebug/index.html`, y el de JaCoCo en `backend/ms-*/target/site/jacoco/index.html`.
- `check` incluye lint, los tests y la regla de Kover (≥ 80 %). `mvnw verify` exige JaCoCo ≥ 85 % de líneas.
- `connectedDebugAndroidTest` requiere el emulador encendido, y antes hay que desinstalar el APK release si está instalado.
- Hay un test de punta a punta (`IdempotenciaBackendRealTest`) que usa el ms-vinculacion real si está levantado en 8082 y se omite si no lo está.

### APK release firmado

```powershell
Copy-Item keystore.properties.example keystore.properties
```

Edita `keystore.properties` con la contraseña del keystore (el equipo la entrega aparte; nunca se versiona) y genera el APK:

```powershell
./gradlew assembleRelease
```

El APK queda en `app/build/outputs/apk/release/app-release.apk`. Sin `keystore.properties` (ni la variable `CIMUCE_STORE_PASSWORD`), el build release se detiene con el mensaje
*"No se puede firmar el release: falta storePassword…"*; el build debug no se ve afectado. En
[`docs/firma/FIRMA.md`](docs/firma/FIRMA.md) se explica cómo hacerlo también desde Android Studio
(*Build › Generate Signed App Bundle or APK*) y cómo verificar la firma.

### Probar el QR

En [`qr-codes/`](qr-codes/README.md) están los 12 QR de prueba (`CIMUC-P-001.png` … `CIMUC-P-012.png`) y
[`feria.html`](qr-codes/feria.html), una hoja A4 imprimible. En la app: **Inicio → botón del Modo Feria** → permite la
cámara → apunta al QR en pantalla o impreso. En el emulador, usa **"Ingresar código manualmente"** (por ejemplo
`CIMUC-P-004`), porque su cámara virtual no encuadra imágenes externas.

## 6. Captura del APK firmado y .jks

| Archivo | Ruta |
|---|---|
| APK release firmado (v1.0.0, 25,7 MB) | [`release/CIMUCE-v1.0.0-release.apk`](release/CIMUCE-v1.0.0-release.apk) |
| Keystore (PKCS12, alias `cimuce`, RSA 2048, 10 000 días) | [`keystore/cimuce-release.jks`](keystore/cimuce-release.jks) |
| Configuración de firma | `signingConfigs.release` en [`app/build.gradle.kts`](app/build.gradle.kts) + [`keystore.properties.example`](keystore.properties.example) |

**SHA-256 del certificado:** `FB:38:4E:82:3E:2E:91:04:86:BC:B3:F1:DC:F4:E2:74:9D:E3:D8:DA:62:FC:A7:FC:E2:96:24:DF:76:73:C6:5B`
(el mismo en `apksigner` y en `keytool`). Firma con los esquemas **v2 y v3**. El detalle está en
[`docs/firma/FIRMA.md`](docs/firma/FIRMA.md) y la salida completa en [`docs/firma/verificacion-apk.txt`](docs/firma/verificacion-apk.txt).

> La llave es **solo académica**: se versiona porque la pauta lo exige y no debe usarse para publicar en una tienda.

**Verificación de la firma** (`apksigner verify --print-certs`):

![apksigner: APK firmado con v2 y v3](docs/capturas/01-apksigner-verify.png)

**El keystore** (`keytool -list -v`):

![keytool: keystore cimuce-release.jks](docs/capturas/02-keytool-jks.png)

**El APK y el .jks versionados en el repositorio** (`keystore.properties` ignorado):

![APK y jks en el repositorio](docs/capturas/03-archivos-apk-jks.png)

**El APK release funcionando en el emulador** (Inicio con el clima, Explorar filtrado por Sustentabilidad, Detalle,
Modo Feria con la cámara y la versión 1.0.0 en la información de la app):

| Inicio | Explorar | Detalle | Modo Feria | Info de la app |
|---|---|---|---|---|
| ![Inicio](docs/capturas/04-release-inicio.png) | ![Explorar](docs/capturas/05-release-explorar.png) | ![Detalle](docs/capturas/06-release-detalle.png) | ![Modo Feria](docs/capturas/07-release-modo-feria.png) | ![Versión 1.0.0](docs/capturas/08-release-info-app.png) |

---

## Arquitectura

```mermaid
flowchart LR
    subgraph APP["App Android (Kotlin + Compose, MVVM)"]
        UI["Pantallas Compose"] --> VM["ViewModels (StateFlow)"]
        VM --> REPO["Repositorios"]
        REPO --> ROOM[("Room v3 (offline-first)")]
        REPO --> DS[("DataStore: perfil y dispositivoId")]
        WM["WorkManager (sincronización)"] --> REPO
        CAM["CameraX + ML Kit (QR)"] --> VM
    end
    REPO -->|"Retrofit · HTTP :8081"| CAT["ms-catalogo (Spring Boot)"]
    REPO -->|"Retrofit · HTTP :8082"| VIN["ms-vinculacion (Spring Boot)"]
    VIN -->|"valida proyectos y QR"| CAT
    CAT --> DBC[("MySQL catalogo_db / H2")]
    VIN --> DBV[("MySQL vinculacion_db / H2")]
    REPO -->|"Retrofit · HTTPS"| OM["Open-Meteo (API externa)"]
```

- **App**: MVVM con `UiState` (Cargando, Exito, Error). DI manual con `AppContainer` (sin Hilt). La UI observa Flows de Room. El catálogo se refresca con 4 GET en paralelo y se guarda en una sola transacción. Las escrituras (solicitudes, favoritos, escaneos) quedan en Room con un estado de sincronización, y un motor de sync las envía y reconcilia con el servidor (WorkManager reintenta con backoff).
- **Backend**: capas controller / service / repository / dto / entity / exception, DTOs separados de las entidades, Bean Validation, `@RestControllerAdvice` y seed sintético (26 ítems, 8 integrantes, 4 novedades). Una base por microservicio.

## Stack

| Capa | Tecnologías y versiones |
|---|---|
| App | Kotlin 2.2.10 · AGP 9.4.1 · Gradle 9.6.0 · Compose BOM 2026.02.01 (Material 3) · Navigation 2.9.6 · Lifecycle 2.9.4 · Coroutines 1.10.2 |
| Red | Retrofit 3.0.0 · OkHttp 4.12.0 (logging solo en debug) · kotlinx.serialization 1.9.0 |
| Persistencia | Room 2.8.5 (KSP 2.3.14) · DataStore 1.2.0 · WorkManager 2.11.2 |
| QR | CameraX 1.6.0 · ML Kit Barcode Scanning 17.3.0 (modelo incluido) · ZXing 3.5.4 (solo para generar los QR de prueba) |
| Pruebas app | JUnit 4.13.2 · MockK 1.14.12 · kotlinx-coroutines-test · Turbine 1.2.1 · MockWebServer 4.12.0 · Room Testing · Kover 0.9.11 |
| Backend | Java 21 · Spring Boot 3.5.16 (Web, Data JPA, Validation, Actuator) · springdoc-openapi 2.10.1 · Maven Wrapper |
| Datos | MySQL 8.4 (Docker, perfil `mysql`) · H2 en archivo (perfil `h2`, por defecto) |
| Pruebas backend | JUnit 5 · Mockito · `@WebMvcTest` · `@SpringBootTest` (H2 en memoria) · JaCoCo 0.8.16 |

## Pruebas y cobertura

| Módulo | Tests | Líneas | Ramas | Regla |
|---|---|---|---|---|
| App (lógica, Kover) | 192 JVM + 4 instrumentados | **98,6 %** | **87,8 %** | ≥ 80 % de líneas (`koverVerifyDebug` en `check`) |
| ms-catalogo (JaCoCo) | 68 | **94,5 %** | **93,0 %** | ≥ 85 % de líneas (service y módulo), ≥ 80 % de ramas |
| ms-vinculacion (JaCoCo) | 68 | **96,5 %** | **94,0 %** | Ídem |

Los ViewModels, los repositorios, el motor de sincronización, los mappers, los parsers y el dominio se miden con
Kover. La UI declarativa y CameraX se excluyen con justificación (ver [`docs/COBERTURA.md`](docs/COBERTURA.md)).
Los reportes HTML y XML están en [`docs/cobertura/`](docs/cobertura/).

## Seguridad

Resumen de la auditoría ([`docs/AUDITORIA.md`](docs/AUDITORIA.md)):

- **Datos y secretos**: no hay secretos en el historial de git. `keystore.properties`, `local.properties`, `.env`, `*.db` y `data/` se ignoran. Las credenciales MySQL son de desarrollo y solo sirven para datos sintéticos.
- **App**: HTTP en texto plano solo hacia `10.0.2.2`, `localhost` y `api.host`. Logging HTTP solo en debug. `allowBackup=false` con reglas explícitas, para no respaldar el `dispositivoId` ni las solicitudes. El único componente propio exportado es la Activity de inicio. Permisos mínimos: `INTERNET`, `ACCESS_NETWORK_STATE` y `CAMERA` (opcional). R8 activo en release.
- **Backend**: validación de entrada (Bean Validation) en ambos lados, errores sin stacktrace, consola H2 solo en el perfil `h2`, solo `health` e `info` en Actuator, contenedores con usuario no root y límites de memoria, y un usuario MySQL por servicio, cada uno sin acceso a la base del otro.
- **Robustez**: `POST /solicitudes` idempotente, timeouts coherentes entre la app y el backend, y pool Hikari con keepalive.

## Estructura del repositorio

```
.
├── app/                           App Android
│   ├── src/main/java/cl/uc/cimuce/
│   │   ├── data/                  local (Room), remote (Retrofit), repository, sync, clima, prefs, seed, mapper
│   │   ├── domain/                clima (CHE, códigos WMO) y qr (QrParser)
│   │   ├── di/                    AppContainer (DI manual)
│   │   └── ui/                    screens, components, navigation, theme y ViewModels
│   ├── src/main/keepRules/        reglas de R8 (AGP 9)
│   ├── src/test/ · src/androidTest/
│   └── schemas/                   esquemas exportados de Room (v1–v3)
├── backend/
│   ├── ms-catalogo/               Spring Boot, puerto 8081
│   ├── ms-vinculacion/            Spring Boot, puerto 8082
│   ├── mysql/init/                creación de bases y usuarios
│   ├── postman/                   colección, environment y su generador
│   ├── scripts/                   start-h2, start-docker, stop (.bat y .sh)
│   ├── docker-compose.yml
│   └── .env.example
├── keystore/cimuce-release.jks    llave de firma (académica)
├── release/                       APK release firmado
├── qr-codes/                      QR de prueba y feria.html
├── docs/                          auditoría, requisitos, cobertura, firma y capturas
├── keystore.properties.example
└── CLAUDE.md                      plan por fases y registro de decisiones técnicas
```

## Solución de problemas

| Problema | Solución |
|---|---|
| La app muestra "Sin conexión · datos guardados" | El backend no está levantado o la app no lo alcanza. Revisa `curl.exe http://localhost:8081/actuator/health`. En un celular físico, revisa `api.host` y el firewall. Mientras tanto la app funciona con lo guardado en Room |
| ANR "isn't responding" o toques que no responden en el emulador | Un emulador encendido por muchas horas en un PC con poca RAM pierde la sincronía del foco de las ventanas. Reinícialo (`adb reboot` o *Cold Boot*) antes de una demo |
| `docker compose up` deja MySQL *unhealthy* o los servicios no pueden autenticarse | El script de inicio de MySQL solo corre con un volumen nuevo. Recréalo: `cd backend; docker compose down -v` y vuelve a ejecutar `start-docker` (borra los datos sintéticos; el seed se recarga) |
| `curl` desde Git Bash con tildes responde 400 "JSON no válido" | Git Bash convierte los argumentos a ANSI: guarda el cuerpo en un archivo UTF-8 y envíalo con `--data-binary @cuerpo.json` |
| La primera respuesta del backend tarda varios segundos | El PC tiene poca memoria libre y Windows pagina la VM de Docker. Cierra programas o limita la memoria de WSL |
| `connectedDebugAndroidTest` falla con `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | Hay un APK firmado con otra llave instalado (por ejemplo, el release): `adb uninstall cl.uc.cimuce` |
| `assembleRelease` dice "No se puede firmar el release" | Falta `keystore.properties` (o `CIMUCE_STORE_PASSWORD`). Ver la sección 5 |

## Documentación

- [`docs/requisitos/REQUERIMIENTOS.md`](docs/requisitos/REQUERIMIENTOS.md): requerimientos y su verificación en la app.
- [`docs/AUDITORIA.md`](docs/AUDITORIA.md): auditoría técnica, matriz de cumplimiento y hallazgos.
- [`docs/COBERTURA.md`](docs/COBERTURA.md): cobertura por módulo, exclusiones y regresión.
- [`docs/firma/FIRMA.md`](docs/firma/FIRMA.md): firma del APK y prueba del release.
- [`CLAUDE.md`](CLAUDE.md): plan por fases y registro de decisiones técnicas.

> Prototipo académico. Los contenidos, nombres y datos de contacto que muestra la app son ficticios y no representan
> información oficial del CIM UC.
