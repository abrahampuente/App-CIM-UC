package cl.uc.cimuce.domain.qr

import java.util.Locale

/**
 * Lee el contenido de un QR del Modo Feria. Acepta el texto plano "CIMUC-P-001" y la URI
 * "cimuc://proyecto/CIMUC-P-001" (sin distinguir mayúsculas y sin espacios extremos).
 * Kotlin puro: se testea en la JVM y lo usan la cámara y el ingreso manual.
 */
object QrParser {

    private val PATRON = Regex("^CIMUC-P-\\d{3}$")
    private const val PREFIJO_URI = "CIMUC://PROYECTO/"

    /** Código normalizado ("CIMUC-P-001") o null si el contenido no es un QR del CIM UC. */
    fun parsear(contenido: String?): String? {
        val texto = contenido?.trim()?.uppercase(Locale.ROOT) ?: return null
        val codigo = if (texto.startsWith(PREFIJO_URI)) texto.removePrefix(PREFIJO_URI).removeSuffix("/") else texto
        return codigo.takeIf { PATRON.matches(it) }
    }

    const val MENSAJE_NO_RECONOCIDO = "Código no reconocido"
}
