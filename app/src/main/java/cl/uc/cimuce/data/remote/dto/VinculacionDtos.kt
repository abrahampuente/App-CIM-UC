package cl.uc.cimuce.data.remote.dto

import kotlinx.serialization.Serializable

/*
 * DTOs de ms-vinculacion (SolicitudRequest/Response, EstadoRequest, FavoritoRequest/Response,
 * EscaneoRequest/Response). Las fechas llegan como ISO-8601 en UTC ("2026-11-27T00:44:12.112Z").
 */

@Serializable
data class SolicitudDto(
    val idSolicitud: Long,
    val nombre: String,
    val organizacion: String,
    val email: String,
    val perfil: String,
    val mensaje: String,
    val idProyecto: Long? = null,
    val estado: String,
    val dispositivoId: String,
    val fechaCreacion: String,
    val fechaActualizacion: String,
    /** Clave de idempotencia con que se creó (null en solicitudes creadas sin ella). */
    val idCliente: String? = null
)

/** estado es opcional: al crear queda PENDIENTE; en PUT se conserva si se omite (explicitNulls = false). */
@Serializable
data class SolicitudRequestDto(
    val nombre: String,
    val organizacion: String,
    val email: String,
    val perfil: String,
    val mensaje: String,
    val idProyecto: Long? = null,
    val estado: String? = null,
    val dispositivoId: String,
    /** Clave de idempotencia: el servidor devuelve la solicitud existente (200) si ya la recibió. */
    val idCliente: String? = null
)

@Serializable
data class EstadoRequestDto(val estado: String)

@Serializable
data class FavoritoDto(
    val idFavorito: Long,
    val dispositivoId: String,
    val idProyecto: Long,
    val fechaCreacion: String
)

@Serializable
data class FavoritoRequestDto(val dispositivoId: String, val idProyecto: Long)

@Serializable
data class EscaneoDto(
    val idEscaneo: Long,
    val dispositivoId: String,
    val codigoQr: String,
    val idProyecto: Long,
    val tituloProyecto: String,
    val fechaEscaneo: String,
    /** Solo viene en la respuesta del POST; en los GET es null. */
    val favoritoCreado: Boolean? = null
)

@Serializable
data class EscaneoRequestDto(val dispositivoId: String, val codigoQr: String)
