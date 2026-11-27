package cl.uc.cimuce.ui.screens.solicitud

import cl.uc.cimuce.data.model.DatosSolicitud
import cl.uc.cimuce.data.model.PerfilUsuario

/** Campos del formulario; claveServidor es el nombre del campo en el error 400 de ms-vinculacion. */
enum class CampoSolicitud(val claveServidor: String) {
    NOMBRE("nombre"),
    ORGANIZACION("organizacion"),
    EMAIL("email"),
    PERFIL("perfil"),
    PROYECTO("idProyecto"),
    MENSAJE("mensaje");

    companion object {
        fun deServidor(clave: String): CampoSolicitud? = entries.find { it.claveServidor == clave }
    }
}

data class CamposSolicitud(
    val nombre: String = "",
    val organizacion: String = "",
    val email: String = "",
    val perfil: PerfilUsuario? = null,
    val idProyecto: Int? = null,
    val mensaje: String = ""
) {
    /** Solo se llama con campos válidos (perfil no nulo). Se envían sin espacios en los extremos. */
    fun aDatos() = DatosSolicitud(
        nombre = nombre.trim(),
        organizacion = organizacion.trim(),
        email = email.trim(),
        perfil = requireNotNull(perfil),
        mensaje = mensaje.trim(),
        idProyecto = idProyecto
    )
}

/**
 * Mismas reglas que SolicitudRequest en ms-vinculacion (Bean Validation):
 * nombre 2–80, organización 2–120, email válido (≤120), perfil obligatorio y mensaje 10–1000.
 * Se valida el texto sin espacios en los extremos, que es lo que se envía.
 */
object ValidadorSolicitud {
    const val NOMBRE_MIN = 2
    const val NOMBRE_MAX = 80
    const val ORGANIZACION_MIN = 2
    const val ORGANIZACION_MAX = 120
    const val EMAIL_MAX = 120
    const val MENSAJE_MIN = 10
    const val MENSAJE_MAX = 1000

    /** Igual a Formatos.REGEX_EMAIL del backend. */
    private val REGEX_EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$")

    fun validar(c: CamposSolicitud): Map<CampoSolicitud, String> = buildMap {
        longitud(c.nombre, NOMBRE_MIN, NOMBRE_MAX)?.let { put(CampoSolicitud.NOMBRE, it) }
        longitud(c.organizacion, ORGANIZACION_MIN, ORGANIZACION_MAX)?.let { put(CampoSolicitud.ORGANIZACION, it) }
        email(c.email)?.let { put(CampoSolicitud.EMAIL, it) }
        if (c.perfil == null) put(CampoSolicitud.PERFIL, "Elige un perfil")
        longitud(c.mensaje, MENSAJE_MIN, MENSAJE_MAX)?.let { put(CampoSolicitud.MENSAJE, it) }
    }

    private fun longitud(valor: String, min: Int, max: Int): String? {
        val largo = valor.trim().length
        return when {
            largo == 0 -> "Es obligatorio"
            largo < min || largo > max -> "Debe tener entre $min y $max caracteres"
            else -> null
        }
    }

    private fun email(valor: String): String? {
        val limpio = valor.trim()
        return when {
            limpio.isEmpty() -> "Es obligatorio"
            limpio.length > EMAIL_MAX -> "No puede superar $EMAIL_MAX caracteres"
            !REGEX_EMAIL.matches(limpio) -> "Debe ser un email válido"
            else -> null
        }
    }
}
