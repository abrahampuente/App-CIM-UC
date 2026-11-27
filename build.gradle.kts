import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.awt.image.BufferedImage
import javax.imageio.ImageIO

// Top-level build file where you can add configuration options common to all sub-projects/modules.

// ZXing SOLO en el classpath del build (tarea de utilidad generarQrsFeria); nunca llega al APK.
buildscript {
    repositories { mavenCentral() }
    dependencies { classpath("com.google.zxing:core:3.5.4") }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
    alias(libs.plugins.kover) apply false
}

/**
 * Genera los QR de prueba del Modo Feria: /qr-codes/CIMUC-P-001.png … 012.png (600×600, margen de 4 módulos)
 * y /qr-codes/feria.html (hoja imprimible). Los títulos salen del mismo seed que ms-catalogo.
 * También copia CIMUC-P-001.png a los assets del test instrumentado de ML Kit.
 * Uso: ./gradlew generarQrsFeria
 */
abstract class GenerarQrsFeria : DefaultTask() {
    @get:InputFile
    abstract val seed: RegularFileProperty

    @get:OutputDirectory
    abstract val salida: DirectoryProperty

    @get:OutputFile
    abstract val assetTest: RegularFileProperty

    @TaskAction
    fun generar() {
        @Suppress("UNCHECKED_CAST")
        val datos = groovy.json.JsonSlurper().parse(seed.get().asFile) as Map<String, Any?>
        @Suppress("UNCHECKED_CAST")
        val proyectos = (datos["proyectos"] as List<Map<String, Any?>>).filter { it["tipoContenido"] == "PROYECTO" }
        val carpeta = salida.get().asFile.apply { mkdirs() }
        val pistas = mapOf(EncodeHintType.MARGIN to 4, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M)
        val tarjetas = StringBuilder()
        proyectos.forEach { p ->
            val id = (p["idProyecto"] as Number).toInt()
            val codigo = "CIMUC-P-%03d".format(id)
            val matriz = QRCodeWriter().encode(codigo, BarcodeFormat.QR_CODE, LADO, LADO, pistas)
            val imagen = BufferedImage(LADO, LADO, BufferedImage.TYPE_INT_RGB)
            for (x in 0 until LADO) for (y in 0 until LADO) {
                imagen.setRGB(x, y, if (matriz.get(x, y)) 0x1E3F2A else 0xFFFFFF) // verde oscuro CIM UC sobre blanco
            }
            ImageIO.write(imagen, "png", carpeta.resolve("$codigo.png"))
            tarjetas.append(
                """
                |    <article class="tarjeta">
                |      <img src="$codigo.png" alt="Código QR $codigo">
                |      <p class="codigo">$codigo</p>
                |      <h2>${html(p["titulo"].toString())}</h2>
                |      <p class="area">${html(p["areaTematica"].toString())} · ${p["anoEjecucion"]}</p>
                |    </article>
                |""".trimMargin()
            )
        }
        carpeta.resolve("feria.html").writeText(PLANTILLA.replace("{{TARJETAS}}", tarjetas.toString().trimEnd()), Charsets.UTF_8)
        carpeta.resolve("CIMUC-P-001.png").copyTo(assetTest.get().asFile.apply { parentFile.mkdirs() }, overwrite = true)
        logger.lifecycle("Generados ${proyectos.size} QR y feria.html en ${carpeta.path}")
    }

    private fun html(texto: String) = texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    private companion object {
        const val LADO = 600
        val PLANTILLA = """
            |<!DOCTYPE html>
            |<html lang="es">
            |<head>
            |  <meta charset="utf-8">
            |  <title>CIM UC Explora · Códigos QR del Modo Feria</title>
            |  <style>
            |    :root { --verde: #1E3F2A; --verde-claro: #3F7148; --crema: #F8F4EE; --caramelo: #C99063; --borde: #E8DFD3; --texto: #2B2118; --secundario: #766758; }
            |    * { box-sizing: border-box; }
            |    body { margin: 0; background: var(--crema); color: var(--texto); font-family: "Inter", "Segoe UI", Arial, sans-serif; }
            |    header { background: linear-gradient(var(--verde), var(--verde-claro)); color: #fff; padding: 28px 36px; }
            |    header .marca { font-size: 13px; letter-spacing: .14em; text-transform: uppercase; opacity: .85; margin: 0; }
            |    header h1 { font-family: "DM Serif Display", Georgia, serif; font-size: 32px; margin: 6px 0 8px; }
            |    header p { margin: 0; opacity: .9; }
            |    main { display: grid; grid-template-columns: repeat(3, 1fr); gap: 18px; padding: 24px 36px 36px; }
            |    .tarjeta { background: #fff; border: 1px solid var(--borde); border-radius: 18px; padding: 16px; text-align: center; break-inside: avoid; }
            |    .tarjeta img { width: 100%; max-width: 220px; aspect-ratio: 1; border-radius: 10px; }
            |    .codigo { display: inline-block; margin: 8px 0 6px; padding: 3px 10px; border-radius: 6px; background: #F5E6DA; color: #8A5A3A; font: 600 14px ui-monospace, Consolas, monospace; }
            |    .tarjeta h2 { font-family: "DM Serif Display", Georgia, serif; color: var(--verde); font-size: 17px; line-height: 1.25; margin: 4px 0 6px; }
            |    .area { color: var(--secundario); font-size: 12px; margin: 0; }
            |    footer { padding: 0 36px 28px; color: var(--secundario); font-size: 12px; }
            |    footer strong { color: var(--caramelo); }
            |    @media print {
            |      @page { size: A4; margin: 12mm; }
            |      body { background: #fff; -webkit-print-color-adjust: exact; print-color-adjust: exact; }
            |      main { padding: 16px 0; gap: 12px; }
            |      header { border-radius: 14px; }
            |    }
            |  </style>
            |</head>
            |<body>
            |  <header>
            |    <p class="marca">Centro UC de Innovación en Madera · CIM UC</p>
            |    <h1>Modo Feria · códigos QR de los stands</h1>
            |    <p>Abre <strong>CIM UC Explora</strong>, toca el botón caramelo del Modo Feria y apunta la cámara a un código.</p>
            |  </header>
            |  <main>
            |{{TARJETAS}}
            |  </main>
            |  <footer>Datos sintéticos de demostración (NF3). Formato aceptado: <strong>CIMUC-P-000</strong> o <strong>cimuc://proyecto/CIMUC-P-000</strong>.</footer>
            |</body>
            |</html>
            |""".trimMargin()
    }
}

tasks.register<GenerarQrsFeria>("generarQrsFeria") {
    group = "cimuce"
    description = "Genera los PNG de los QR de los 12 proyectos y la hoja imprimible qr-codes/feria.html"
    seed.set(layout.projectDirectory.file("backend/ms-catalogo/src/main/resources/seed/catalogo-seed.json"))
    salida.set(layout.projectDirectory.dir("qr-codes"))
    assetTest.set(layout.projectDirectory.file("app/src/androidTest/assets/qr/CIMUC-P-001.png"))
}
