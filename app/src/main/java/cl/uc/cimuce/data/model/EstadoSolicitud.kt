package cl.uc.cimuce.data.model

/** Estado de una solicitud de contacto en ms-vinculacion. RESPONDIDA es final. */
enum class EstadoSolicitud(val etiqueta: String) {
    PENDIENTE("Pendiente"),
    EN_REVISION("En revisión"),
    RESPONDIDA("Respondida")
}
