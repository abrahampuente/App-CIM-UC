package cl.uc.cimuce.data.model

/** Lo que el usuario escribe en el formulario de solicitud. */
data class DatosSolicitud(
    val nombre: String,
    val organizacion: String,
    val email: String,
    val perfil: PerfilUsuario,
    val mensaje: String,
    val idProyecto: Int? = null
)

/** Solicitud de contacto tal como la muestra "Mis solicitudes". */
data class Solicitud(
    val localId: Long,
    val remoteId: Long?,
    val datos: DatosSolicitud,
    val estado: EstadoSolicitud,
    /** epoch millis */
    val fechaCreacion: Long,
    /** true mientras haya cambios locales que aún no llegan al servidor. */
    val pendienteSync: Boolean,
    /** Rechazo del servidor que el usuario debe corregir (400/404). */
    val errorSync: String? = null,
    val camposError: Map<String, String> = emptyMap()
) {
    /** Una solicitud RESPONDIDA es final: no se puede editar (el backend responde 409). */
    val editable: Boolean get() = estado != EstadoSolicitud.RESPONDIDA
}
