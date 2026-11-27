# Firma del APK release — CIM UC Explora v1.0.0 (IE 3.3.1)

> **Llave solo académica.** `keystore/cimuce-release.jks` se versiona porque la pauta lo exige. Esa llave **no**
> debe usarse para publicar en Google Play ni en ninguna tienda: cualquiera con acceso al repositorio y a la
> contraseña podría firmar una app que se haga pasar por esta. En un proyecto real, el keystore va fuera del
> repositorio (gestor de secretos o Play App Signing).

## Datos de la firma

| Campo | Valor |
|---|---|
| Keystore | `keystore/cimuce-release.jks` (PKCS12, versionado) |
| Alias | `cimuce` |
| Algoritmo | RSA 2048, certificado autofirmado SHA384withRSA |
| Validez | 10 000 días (2026-11-27 → 2054-04-14) |
| DN | `CN=CIM UC Explora, OU=Equipo CIMUCE, O=Duoc UC, L=Santiago, ST=RM, C=CL` |
| SHA-256 del certificado | `FB:38:4E:82:3E:2E:91:04:86:BC:B3:F1:DC:F4:E2:74:9D:E3:D8:DA:62:FC:A7:FC:E2:96:24:DF:76:73:C6:5B` |
| Esquemas | v2 y v3 (v1 desactivado: `minSdk 26`, la firma JAR solo hace falta bajo API 24) |
| APK | `release/CIMUCE-v1.0.0-release.apk` — versionCode 1, versionName 1.0.0 |

La salida completa de `apksigner` y `keytool` está en [`verificacion-apk.txt`](verificacion-apk.txt) (sin contraseñas).

## Credenciales

La contraseña **no** está en el repositorio. Gradle la lee, en este orden:

1. `keystore.properties` en la raíz (ignorado por git). Se crea copiando [`keystore.properties.example`](../../keystore.properties.example) y poniendo la contraseña del equipo.
2. Si no existe ese archivo: variables de entorno `CIMUCE_STORE_PASSWORD` (obligatoria), `CIMUCE_KEY_PASSWORD` (por defecto la misma), `CIMUCE_KEY_ALIAS` (por defecto `cimuce`) y `CIMUCE_STORE_FILE` (por defecto `keystore/cimuce-release.jks`).

En PKCS12 la contraseña de la key es la misma que la del store. Sin credenciales, `assembleDebug`, `check` y los tests funcionan igual; solo empaquetar el release falla, con este mensaje:
`No se puede firmar el release: falta storePassword (keystore.properties o CIMUCE_STORE_PASSWORD)…`

## Regenerar el APK

### Por terminal

```powershell
Copy-Item keystore.properties.example keystore.properties   # y editar la contraseña (solo la primera vez)
```

```powershell
./gradlew assembleRelease
```

```powershell
Copy-Item app/build/outputs/apk/release/app-release.apk release/CIMUCE-v1.0.0-release.apk
```

Sin archivo, solo con variables de entorno (la sesión de PowerShell no guarda nada en disco):

```powershell
$env:CIMUCE_STORE_PASSWORD = Read-Host "Contraseña del keystore"; ./gradlew assembleRelease
```

El release usa R8 (`isMinifyEnabled = true`, `isShrinkResources = true`). Las reglas propias están en `app/src/main/keepRules/rules.keep` (en AGP 9 este archivo reemplaza a `proguard-rules.pro`), y el `mapping.txt` para leer stack traces queda en `app/build/outputs/mapping/release/`.

### Con Android Studio

1. **Build › Generate Signed App Bundle or APK…** → **APK** → *Next*.
2. *Key store path*: **Choose existing…** → `keystore/cimuce-release.jks` (el del repositorio).
3. *Key store password* y *Key password*: la contraseña del equipo (la misma en los dos campos). *Key alias*: `cimuce`.
4. *Next* → variante **release** → *Create*. El APK queda en `app/release/app-release.apk`.

(Con `keystore.properties` presente, **Build › Build App Bundle(s) / APK(s) › Build APK(s)** con la variante release también firma solo.)

## Verificar la firma

`apksigner` está en el Android SDK (`build-tools/36.0.0`). `keytool` viene con el JDK 21.

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\build-tools\36.0.0\apksigner.bat" verify --verbose --print-certs release/CIMUCE-v1.0.0-release.apk
```

```powershell
& "C:\Program Files\Java\jdk-21\bin\keytool.exe" -list -v -keystore keystore/cimuce-release.jks -alias cimuce
```

Hay que comprobar dos cosas:

- `apksigner` muestra `Verified using v2 scheme … true` y `Verified using v3 scheme … true`.
- El `certificate SHA-256 digest` de `apksigner` (`fb384e82…7673c65b`) coincide con la línea `SHA256:` de `keytool` (`FB:38:4E:…:C6:5B`).

## Prueba del APK release (2026-11-27, emulador Pixel 4a, backend Docker con MySQL)

Se desinstaló el debug y se instaló el release con `adb install`. Primera prueba: R8 había roto ML Kit
(`NoSuchMethodException: …CommonComponentRegistrar.<init> []`, porque los registrars se instancian por reflexión
desde `<meta-data>` del manifest). Se agregó una regla `-keep` para las implementaciones de
`ComponentRegistrar` y se repitió todo con el APK final:

| Flujo | Resultado |
|---|---|
| Instalación y primer arranque | ✅ `adb install` OK, no depurable, primer arranque en 2,7 s sin ANR |
| Onboarding (Empresa) | ✅ |
| Inicio con clima de Open-Meteo | ✅ 17,5 °C, humedad 77 %, CHE 15,2 %, "Fuente: Open-Meteo · actualizado hace un momento" |
| Refresco del catálogo | ✅ 4 GET en paralelo (200) y pull de solicitudes, favoritos y escaneos |
| Explorar con filtros | ✅ 26 → Proyectos 12 → Ingeniería Estructural 3 → "uniones" 1 |
| Detalle | ✅ título, imagen, año 2024, "En curso", descripción e integrantes |
| Sheet de integrante | ✅ Dr. Andrés Iturriaga, 10 iniciativas → Contactar |
| CRUD de solicitudes contra el backend | ✅ crear (POST 201), editar (PUT 200), eliminar tras el "Deshacer" (DELETE 204) |
| Favoritos | ✅ ♡ (POST /favoritos 201) |
| Escáner QR: permiso y vista previa | ✅ diálogo de permiso → vista previa de CameraX, modelo de ML Kit cargado; la cámara se libera al cerrar (`Active Camera Clients: []`) |
| Escáner QR: ingreso manual | ✅ `CIMUC-P-007` → "¡Proyecto guardado!" (POST escaneo 201 + favorito 201) |
| Sin conexión | ✅ Wi-Fi y datos apagados: banner "Sin conexión · datos guardados" con 26 ítems desde Room; la solicitud nueva queda "Guardada · se enviará al recuperar conexión" |
| Recuperación de red | ✅ se envió sola (POST 201) con su `idCliente` guardado en MySQL y quedó "Sincronizada" |
| logcat | ✅ 0 `FATAL`, 0 `SerializationException` / `NoSuchMethodException` / `ClassNotFoundException`, 0 crashes y 0 ANR |
