# Códigos QR del Modo Feria

QR de prueba de los 12 proyectos del catálogo (datos sintéticos). Cada PNG (600×600, con margen)
contiene el texto `CIMUC-P-001` … `CIMUC-P-012`. La app también acepta la URI `cimuc://proyecto/CIMUC-P-001`.

- `CIMUC-P-001.png` … `CIMUC-P-012.png`: un código por proyecto.
- `feria.html`: hoja imprimible (A4) con los 12 QR, su código y el título del proyecto, para el stand o la defensa.

Se generan con ZXing desde el seed de ms-catalogo (ZXing solo está en el classpath del build, no en el APK):

```
./gradlew generarQrsFeria
```

## Probar en un celular

1. Abre `feria.html` en el computador (o imprímelo).
2. En la app: **Inicio → botón caramelo del Modo Feria** → permite la cámara → apunta al QR.
3. Si el proyecto no estaba guardado aparece **"¡Proyecto guardado!"** con *Ver proyecto* y *Seguir escaneando*.

## Probar en el emulador

- **Cámara virtual:** la cámara trasera del emulador es una escena 3D (*VirtualScene*). Carga un PNG como póster
  con `adb emu virtualscene-image wall <ruta>\CIMUC-P-002.png` (o desde *Extended controls → Camera*) y muévete
  por la escena con Alt + W/A/S/D y el mouse hasta encuadrar el póster: el póster no queda frente a la cámara
  al abrirla. También sirve configurar la cámara como *Webcam0* y apuntar la webcam a `feria.html` en pantalla.
- **Decodificación sin cámara:** el test instrumentado `DecodificacionQrMlKitTest` procesa `CIMUC-P-001.png`
  con ML Kit (`./gradlew connectedDebugAndroidTest`).
- **Sin cámara:** usa **"Ingresar código manualmente"** en el escáner y escribe, por ejemplo, `CIMUC-P-004`.
- **Permiso por adb:** `adb shell pm grant cl.uc.cimuce android.permission.CAMERA`
  (y `pm revoke` para probar la explicación y el botón *Abrir ajustes*).
