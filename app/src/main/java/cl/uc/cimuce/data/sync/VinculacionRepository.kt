package cl.uc.cimuce.data.sync

import cl.uc.cimuce.data.model.DatosSolicitud
import cl.uc.cimuce.data.model.Solicitud
import cl.uc.cimuce.data.remote.ApiError
import cl.uc.cimuce.data.remote.Resultado
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/** Resultado de crear o editar una solicitud, para que el formulario sepa qué mostrar. */
sealed interface ResultadoEnvio {
    /** Llegó al servidor. */
    data class Enviada(val localId: Long) : ResultadoEnvio

    /** Quedó guardada en el teléfono; se enviará al recuperar conexión. */
    data class Pendiente(val localId: Long) : ResultadoEnvio

    /** El servidor la rechazó (400 o proyecto inexistente): hay que corregir los campos. */
    data class Rechazada(val localId: Long, val mensaje: String, val campos: Map<String, String>) : ResultadoEnvio

    /** 409: la solicitud ya estaba RESPONDIDA; se restauraron los datos del servidor. */
    data class Conflicto(val mensaje: String) : ResultadoEnvio

    data class Fallida(val mensaje: String) : ResultadoEnvio
}

data class EstadoVinculacion(val sincronizando: Boolean = false, val ultimoError: ApiError? = null)

/**
 * Solicitudes, favoritos y escaneos con ms-vinculacion (offline-first):
 * toda escritura va primero a Room con su estadoSync; luego se empujan los pendientes
 * (solicitudes → favoritos → escaneos) y se trae lo del servidor por dispositivoId.
 */
interface VinculacionRepository {
    val solicitudes: Flow<List<Solicitud>>
    fun observarSolicitud(localId: Long): Flow<Solicitud?>
    val estado: StateFlow<EstadoVinculacion>

    /** Mensajes para la UI (p. ej. una edición revertida por 409). */
    val avisos: SharedFlow<String>

    suspend fun crearSolicitud(datos: DatosSolicitud): ResultadoEnvio
    suspend fun actualizarSolicitud(localId: Long, datos: DatosSolicitud): ResultadoEnvio
    suspend fun eliminarSolicitud(localId: Long)

    /** Push de pendientes + pull y reconciliación. Error = algo quedó pendiente (sin conexión o servidor). */
    suspend fun sincronizar(): Resultado<Unit>

    /** Lanza [sincronizar] sin esperar (después de marcar un favorito o escanear un QR). */
    fun sincronizarEnSegundoPlano()
}
