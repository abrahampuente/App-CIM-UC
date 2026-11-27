package cl.uc.cimuce.data.mapper

import cl.uc.cimuce.data.local.entity.EstadoSyncSolicitud
import cl.uc.cimuce.data.local.entity.SolicitudEntity
import cl.uc.cimuce.data.model.DatosSolicitud
import cl.uc.cimuce.data.model.EstadoSolicitud
import cl.uc.cimuce.data.model.Solicitud
import cl.uc.cimuce.data.model.PerfilUsuario
import cl.uc.cimuce.data.remote.dto.SolicitudDto
import cl.uc.cimuce.data.remote.dto.SolicitudRequestDto
import java.time.Instant

/** ISO-8601 del backend → epoch millis; si no se puede leer, usa el valor de respaldo. */
fun instanteAMillis(iso: String?, respaldo: Long): Long =
    iso?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() } ?: respaldo

/**
 * Solicitud del servidor → fila local sincronizada (conserva el localId si ya existía y, si el servidor no la
 * conoce, el idCliente local).
 */
fun SolicitudDto.aEntity(
    localId: Long = 0,
    ahora: Long = System.currentTimeMillis(),
    idClienteLocal: String? = null
) = SolicitudEntity(
    localId = localId,
    remoteId = idSolicitud,
    nombre = nombre,
    organizacion = organizacion,
    email = email,
    perfil = PerfilUsuario.entries.find { it.name == perfil } ?: PerfilUsuario.EMPRESA,
    mensaje = mensaje,
    idProyecto = idProyecto?.toInt(),
    estado = EstadoSolicitud.entries.find { it.name == estado } ?: EstadoSolicitud.PENDIENTE,
    dispositivoId = dispositivoId,
    fechaCreacion = instanteAMillis(fechaCreacion, ahora),
    fechaActualizacion = instanteAMillis(fechaActualizacion, ahora),
    estadoSync = EstadoSyncSolicitud.SINCRONIZADO,
    idCliente = idCliente ?: idClienteLocal
)

fun SolicitudEntity.aRequest(enviarEstado: Boolean) = SolicitudRequestDto(
    nombre = nombre,
    organizacion = organizacion,
    email = email,
    perfil = perfil.name,
    mensaje = mensaje,
    idProyecto = idProyecto?.toLong(),
    estado = if (enviarEstado) estado.name else null,
    dispositivoId = dispositivoId,
    idCliente = idCliente
)

fun SolicitudEntity.aDominio() = Solicitud(
    localId = localId,
    remoteId = remoteId,
    datos = DatosSolicitud(nombre, organizacion, email, perfil, mensaje, idProyecto),
    estado = estado,
    fechaCreacion = fechaCreacion,
    pendienteSync = estadoSync != EstadoSyncSolicitud.SINCRONIZADO,
    errorSync = errorSync,
    camposError = camposError
)
