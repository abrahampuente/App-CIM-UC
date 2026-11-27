package cl.uc.cimuce.data.remote.dto

import kotlinx.serialization.Serializable

/** Error uniforme de ambos microservicios: {timestamp, status, error, mensaje, campos}. */
@Serializable
data class ErrorDto(
    val timestamp: String? = null,
    val status: Int? = null,
    val error: String? = null,
    val mensaje: String? = null,
    val campos: Map<String, String> = emptyMap()
)
