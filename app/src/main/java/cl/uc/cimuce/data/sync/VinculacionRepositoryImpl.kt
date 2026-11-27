package cl.uc.cimuce.data.sync

import android.util.Log
import cl.uc.cimuce.data.local.dao.EscaneoDao
import cl.uc.cimuce.data.local.dao.FavoritoDao
import cl.uc.cimuce.data.local.dao.SolicitudDao
import cl.uc.cimuce.data.local.entity.EscaneoEntity
import cl.uc.cimuce.data.local.entity.EstadoSyncEscaneo
import cl.uc.cimuce.data.local.entity.EstadoSyncFavorito
import cl.uc.cimuce.data.local.entity.EstadoSyncSolicitud
import cl.uc.cimuce.data.local.entity.FavoritoEntity
import cl.uc.cimuce.data.local.entity.SolicitudEntity
import cl.uc.cimuce.data.mapper.aDominio
import cl.uc.cimuce.data.mapper.aEntity
import cl.uc.cimuce.data.mapper.aRequest
import cl.uc.cimuce.data.mapper.instanteAMillis
import cl.uc.cimuce.data.model.DatosSolicitud
import cl.uc.cimuce.data.model.EstadoSolicitud
import cl.uc.cimuce.data.model.Solicitud
import cl.uc.cimuce.data.prefs.PreferenciasRepository
import cl.uc.cimuce.data.remote.ApiError
import cl.uc.cimuce.data.remote.Resultado
import cl.uc.cimuce.data.remote.TipoError
import cl.uc.cimuce.data.remote.VinculacionApi
import cl.uc.cimuce.data.remote.dto.EscaneoDto
import cl.uc.cimuce.data.remote.dto.EscaneoRequestDto
import cl.uc.cimuce.data.remote.dto.FavoritoDto
import cl.uc.cimuce.data.remote.dto.FavoritoRequestDto
import cl.uc.cimuce.data.remote.dto.SolicitudDto
import cl.uc.cimuce.data.remote.llamar
import cl.uc.cimuce.data.remote.llamarSinCuerpo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import java.util.UUID

class VinculacionRepositoryImpl(
    private val api: VinculacionApi,
    private val solicitudDao: SolicitudDao,
    private val favoritoDao: FavoritoDao,
    private val escaneoDao: EscaneoDao,
    private val preferencias: PreferenciasRepository,
    private val transaccion: Transaccionador,
    private val programador: ProgramadorSincronizacion,
    private val json: Json,
    private val scope: CoroutineScope,
    private val reloj: () -> Long = System::currentTimeMillis,
    /** Genera la clave de idempotencia de cada solicitud nueva (inyectable para los tests). */
    private val nuevoIdCliente: () -> String = { UUID.randomUUID().toString() }
) : VinculacionRepository {

    private val _estado = MutableStateFlow(EstadoVinculacion())
    override val estado: StateFlow<EstadoVinculacion> = _estado.asStateFlow()

    private val _avisos = MutableSharedFlow<String>(extraBufferCapacity = 4)
    override val avisos: SharedFlow<String> = _avisos.asSharedFlow()

    private val mutex = Mutex()

    override val solicitudes: Flow<List<Solicitud>> =
        solicitudDao.observarVisibles().map { lista -> lista.map { it.aDominio() } }

    override fun observarSolicitud(localId: Long): Flow<Solicitud?> =
        solicitudDao.observarPorLocalId(localId).map { it?.aDominio() }

    // ---------------------------------------------------------------- escrituras (Room primero)

    override suspend fun crearSolicitud(datos: DatosSolicitud): ResultadoEnvio {
        val ahora = reloj()
        val localId = solicitudDao.insertar(
            SolicitudEntity(
                nombre = datos.nombre.trim(),
                organizacion = datos.organizacion.trim(),
                email = datos.email.trim().lowercase(),
                perfil = datos.perfil,
                mensaje = datos.mensaje.trim(),
                idProyecto = datos.idProyecto,
                dispositivoId = preferencias.dispositivoId(),
                fechaCreacion = ahora,
                fechaActualizacion = ahora,
                estadoSync = EstadoSyncSolicitud.PENDIENTE_CREAR,
                idCliente = nuevoIdCliente()
            )
        )
        return enviarYEvaluar(localId)
    }

    override suspend fun actualizarSolicitud(localId: Long, datos: DatosSolicitud): ResultadoEnvio {
        val actual = solicitudDao.obtener(localId) ?: return ResultadoEnvio.Fallida(MENSAJE_NO_EXISTE)
        if (actual.estado == EstadoSolicitud.RESPONDIDA && actual.estadoSync == EstadoSyncSolicitud.SINCRONIZADO) {
            return ResultadoEnvio.Conflicto(MENSAJE_RESPONDIDA)
        }
        // Si nunca llegó al servidor sigue siendo una creación; si no, es una actualización.
        val nuevoEstado = if (actual.remoteId == null) EstadoSyncSolicitud.PENDIENTE_CREAR
        else EstadoSyncSolicitud.PENDIENTE_ACTUALIZAR
        solicitudDao.actualizar(
            actual.copy(
                nombre = datos.nombre.trim(),
                organizacion = datos.organizacion.trim(),
                email = datos.email.trim().lowercase(),
                perfil = datos.perfil,
                mensaje = datos.mensaje.trim(),
                idProyecto = datos.idProyecto,
                fechaActualizacion = reloj(),
                estadoSync = nuevoEstado,
                errorSync = null,
                camposError = emptyMap()
            )
        )
        return enviarYEvaluar(localId)
    }

    override suspend fun eliminarSolicitud(localId: Long) {
        val actual = solicitudDao.obtener(localId) ?: return
        if (actual.remoteId == null) {
            solicitudDao.eliminar(localId) // nunca llegó al servidor
        } else {
            solicitudDao.actualizar(actual.copy(estadoSync = EstadoSyncSolicitud.PENDIENTE_ELIMINAR, errorSync = null))
            sincronizarInterno()
        }
    }

    override fun sincronizarEnSegundoPlano() {
        scope.launch { sincronizar() }
    }

    override suspend fun sincronizar(): Resultado<Unit> {
        val resumen = sincronizarInterno()
        return resumen.error?.let { Resultado.Error(it) } ?: Resultado.Exito(Unit)
    }

    private suspend fun enviarYEvaluar(localId: Long): ResultadoEnvio {
        val resumen = sincronizarInterno()
        resumen.conflictos[localId]?.let { return ResultadoEnvio.Conflicto(it) }
        val guardada = solicitudDao.obtener(localId) ?: return ResultadoEnvio.Fallida(MENSAJE_NO_EXISTE)
        return when {
            guardada.errorSync != null -> ResultadoEnvio.Rechazada(localId, guardada.errorSync, guardada.camposError)
            guardada.estadoSync == EstadoSyncSolicitud.SINCRONIZADO -> ResultadoEnvio.Enviada(localId)
            else -> ResultadoEnvio.Pendiente(localId)
        }
    }

    // ---------------------------------------------------------------- sincronización

    private data class ResumenSync(val error: ApiError?, val conflictos: Map<Long, String>)

    /** Acumula el resultado de una pasada: un error SIN_CONEXION corta el resto; los demás solo se recuerdan. */
    private class Pasada {
        var corte: ApiError? = null
        var transitorio: ApiError? = null
        val conflictos = mutableMapOf<Long, String>()
        val cortada get() = corte != null

        fun registrar(error: ApiError?) {
            when {
                error == null -> Unit
                error.tipo == TipoError.SIN_CONEXION -> corte = error
                else -> transitorio = error
            }
        }
    }

    private suspend fun sincronizarInterno(): ResumenSync = mutex.withLock {
        _estado.update { it.copy(sincronizando = true) }
        val pasada = Pasada()
        try {
            val dispositivo = preferencias.dispositivoId()
            empujarSolicitudes(pasada)
            if (!pasada.cortada) empujarFavoritos(dispositivo, pasada)
            if (!pasada.cortada) empujarEscaneos(dispositivo, pasada)
            if (!pasada.cortada) traerYReconciliar(dispositivo, pasada)
        } finally {
            val error = pasada.corte ?: pasada.transitorio
            _estado.value = EstadoVinculacion(sincronizando = false, ultimoError = error)
        }
        val error = pasada.corte ?: pasada.transitorio
        if (error != null || hayPendientesReintentables()) {
            Log.i(TAG, "Quedan pendientes (${error?.tipo ?: "sin error"}): se programa WorkManager")
            programador.programar()
        }
        ResumenSync(error, pasada.conflictos)
    }

    private suspend fun empujarSolicitudes(pasada: Pasada) {
        for (s in solicitudDao.pendientes()) {
            if (pasada.cortada) return
            // Rechazada por el servidor: espera a que el usuario la corrija (salvo que la quiera borrar).
            if (s.errorSync != null && s.estadoSync != EstadoSyncSolicitud.PENDIENTE_ELIMINAR) continue
            when (s.estadoSync) {
                EstadoSyncSolicitud.PENDIENTE_CREAR -> {
                    // Filas anteriores a la v3 no tienen clave: se le asigna una antes del primer POST.
                    val conClave = if (s.idCliente != null) s else s.copy(idCliente = nuevoIdCliente()).also { solicitudDao.actualizar(it) }
                    when (val r = llamar(json) { api.crearSolicitud(conClave.aRequest(enviarEstado = false)) }) {
                        is Resultado.Exito -> {
                            val delServidor = r.datos.aEntity(localId = s.localId, ahora = reloj(), idClienteLocal = conClave.idCliente)
                            if (mismosDatos(delServidor, conClave)) {
                                solicitudDao.actualizar(delServidor)
                            } else {
                                // Reintento idempotente (200): el servidor ya la tenía, pero el usuario la editó mientras
                                // tanto. Se enlaza con su remoteId y se envía la edición como PUT.
                                val enlazada = conClave.copy(
                                    remoteId = delServidor.remoteId, estado = delServidor.estado,
                                    estadoSync = EstadoSyncSolicitud.PENDIENTE_ACTUALIZAR
                                )
                                solicitudDao.actualizar(enlazada)
                                empujarActualizacion(enlazada, delServidor.remoteId!!, pasada)
                            }
                        }
                        is Resultado.Error -> pasada.registrar(marcarRechazo(conClave, r.error))
                    }
                }

                EstadoSyncSolicitud.PENDIENTE_ACTUALIZAR -> {
                    val remoteId = s.remoteId ?: continue
                    empujarActualizacion(s, remoteId, pasada)
                }

                EstadoSyncSolicitud.PENDIENTE_ELIMINAR -> {
                    val remoteId = s.remoteId
                    if (remoteId == null) {
                        solicitudDao.eliminar(s.localId)
                    } else when (val r = llamarSinCuerpo(json) { api.eliminarSolicitud(remoteId) }) {
                        is Resultado.Exito -> solicitudDao.eliminar(s.localId)
                        is Resultado.Error ->
                            if (r.error.tipo == TipoError.NO_ENCONTRADO) solicitudDao.eliminar(s.localId) // ya no estaba
                            else pasada.registrar(r.error)
                    }
                }

                EstadoSyncSolicitud.SINCRONIZADO -> Unit
            }
        }
    }

    private suspend fun empujarActualizacion(s: SolicitudEntity, remoteId: Long, pasada: Pasada) {
        when (val r = llamar(json) { api.actualizarSolicitud(remoteId, s.aRequest(enviarEstado = false)) }) {
            is Resultado.Exito -> solicitudDao.actualizar(r.datos.aEntity(localId = s.localId, ahora = reloj(), idClienteLocal = s.idCliente))
            is Resultado.Error -> when (r.error.tipo) {
                // 409: ya estaba RESPONDIDA → se revierte a la versión del servidor y se avisa.
                TipoError.CONFLICTO -> pasada.registrar(revertirAlServidor(s, remoteId, r.error.mensaje, pasada))
                // 404: la eliminaron en el servidor.
                TipoError.NO_ENCONTRADO -> {
                    solicitudDao.eliminar(s.localId)
                    _avisos.tryEmit("Una solicitud ya no existe en el servidor y se quitó de la lista")
                }
                else -> pasada.registrar(marcarRechazo(s, r.error))
            }
        }
    }

    /** Lo que el usuario escribió (el servidor normaliza igual que la app: trim y email en minúsculas). */
    private fun mismosDatos(a: SolicitudEntity, b: SolicitudEntity) =
        a.nombre == b.nombre && a.organizacion == b.organizacion && a.email == b.email &&
            a.perfil == b.perfil && a.mensaje == b.mensaje && a.idProyecto == b.idProyecto

    /** 400/404 (y cualquier rechazo que no se arregla reintentando) quedan visibles en el registro. */
    private suspend fun marcarRechazo(s: SolicitudEntity, error: ApiError): ApiError? = when (error.tipo) {
        TipoError.SIN_CONEXION, TipoError.SERVIDOR -> error // sigue pendiente, se reintenta
        else -> {
            val campos = if (error.tipo == TipoError.NO_ENCONTRADO && s.idProyecto != null && error.campos.isEmpty()) {
                mapOf("idProyecto" to error.mensaje)
            } else error.campos
            solicitudDao.actualizar(s.copy(errorSync = error.mensaje, camposError = campos))
            null
        }
    }

    private suspend fun revertirAlServidor(s: SolicitudEntity, remoteId: Long, mensaje: String, pasada: Pasada): ApiError? =
        when (val r = llamar(json) { api.solicitud(remoteId) }) {
            is Resultado.Exito -> {
                solicitudDao.actualizar(r.datos.aEntity(localId = s.localId, ahora = reloj(), idClienteLocal = s.idCliente))
                pasada.conflictos[s.localId] = mensaje
                _avisos.tryEmit("$mensaje. Se restauraron los datos del servidor.")
                null
            }
            is Resultado.Error -> r.error
        }

    private suspend fun empujarFavoritos(dispositivo: String, pasada: Pasada) {
        for (f in favoritoDao.pendientes()) {
            if (pasada.cortada) return
            when (f.estadoSync) {
                EstadoSyncFavorito.PENDIENTE_AGREGAR ->
                    when (val r = llamar(json) { api.agregarFavorito(FavoritoRequestDto(dispositivo, f.idProyecto.toLong())) }) {
                        is Resultado.Exito -> favoritoDao.cambiarEstado(f.idProyecto, EstadoSyncFavorito.SINCRONIZADO)
                        is Resultado.Error -> when (r.error.tipo) {
                            // 409: ya estaba en el servidor (p. ej. lo creó un escaneo) → queda sincronizado.
                            TipoError.CONFLICTO -> favoritoDao.cambiarEstado(f.idProyecto, EstadoSyncFavorito.SINCRONIZADO)
                            // 404/400: el proyecto no existe en el catálogo → no tiene sentido guardarlo.
                            TipoError.NO_ENCONTRADO, TipoError.VALIDACION -> favoritoDao.eliminar(f.idProyecto)
                            else -> pasada.registrar(r.error)
                        }
                    }

                EstadoSyncFavorito.PENDIENTE_ELIMINAR ->
                    when (val r = llamarSinCuerpo(json) { api.eliminarFavorito(dispositivo, f.idProyecto.toLong()) }) {
                        is Resultado.Exito -> favoritoDao.eliminar(f.idProyecto)
                        is Resultado.Error ->
                            if (r.error.tipo == TipoError.NO_ENCONTRADO) favoritoDao.eliminar(f.idProyecto)
                            else pasada.registrar(r.error)
                    }

                EstadoSyncFavorito.SINCRONIZADO -> Unit
            }
        }
    }

    private suspend fun empujarEscaneos(dispositivo: String, pasada: Pasada) {
        for (e in escaneoDao.pendientes()) {
            if (pasada.cortada) return
            when (val r = llamar(json) { api.registrarEscaneo(EscaneoRequestDto(dispositivo, e.codigoQr)) }) {
                // El servidor también agrega el favorito si faltaba (favoritoCreado); el pull lo reconcilia sin duplicar.
                is Resultado.Exito -> escaneoDao.marcarSincronizado(e.localId, r.datos.idEscaneo)
                is Resultado.Error -> when (r.error.tipo) {
                    TipoError.NO_ENCONTRADO, TipoError.VALIDACION -> escaneoDao.eliminar(e.localId) // QR desconocido
                    else -> pasada.registrar(r.error)
                }
            }
        }
    }

    private suspend fun traerYReconciliar(dispositivo: String, pasada: Pasada) {
        val remoto = llamar(json) {
            coroutineScope {
                val solicitudes = async { api.solicitudes(dispositivo) }
                val favoritos = async { api.favoritos(dispositivo) }
                val escaneos = async { api.escaneos(dispositivo) }
                Triple(solicitudes.await(), favoritos.await(), escaneos.await())
            }
        }
        when (remoto) {
            is Resultado.Error -> pasada.registrar(remoto.error)
            is Resultado.Exito -> transaccion.ejecutar {
                reconciliarSolicitudes(remoto.datos.first)
                reconciliarFavoritos(remoto.datos.second)
                reconciliarEscaneos(remoto.datos.third)
            }
        }
    }

    /** El servidor manda para lo SINCRONIZADO; lo PENDIENTE_* local no se pisa (se empujará después). */
    private suspend fun reconciliarSolicitudes(servidor: List<SolicitudDto>) {
        val locales = solicitudDao.todas()
        val porRemoteId = locales.filter { it.remoteId != null }.associateBy { it.remoteId }
        // Creaciones locales aún sin remoteId: si el servidor ya tiene una con la misma clave, el próximo POST
        // (idempotente) las enlaza; mientras tanto no se inserta una copia.
        val clavesPendientes = locales.filter { it.remoteId == null }.mapNotNull { it.idCliente?.lowercase() }.toSet()
        val nuevas = mutableListOf<SolicitudEntity>()
        for (dto in servidor) {
            val local = porRemoteId[dto.idSolicitud]
            when {
                local == null && dto.idCliente?.lowercase() in clavesPendientes -> Unit
                local == null -> nuevas += dto.aEntity(ahora = reloj())
                local.estadoSync == EstadoSyncSolicitud.SINCRONIZADO -> {
                    val actualizada = dto.aEntity(localId = local.localId, ahora = reloj(), idClienteLocal = local.idCliente)
                    if (actualizada != local) solicitudDao.actualizar(actualizada)
                }
                else -> Unit
            }
        }
        if (nuevas.isNotEmpty()) solicitudDao.insertarTodas(nuevas)
        val idsServidor = servidor.map { it.idSolicitud }.toSet()
        locales.filter { it.estadoSync == EstadoSyncSolicitud.SINCRONIZADO && it.remoteId != null && it.remoteId !in idsServidor }
            .forEach { solicitudDao.eliminar(it.localId) }
    }

    private suspend fun reconciliarFavoritos(servidor: List<FavoritoDto>) {
        val locales = favoritoDao.todos().associateBy { it.idProyecto }
        for (dto in servidor) {
            val id = dto.idProyecto.toInt()
            if (locales[id] == null) {
                favoritoDao.guardar(FavoritoEntity(id, instanteAMillis(dto.fechaCreacion, reloj()), EstadoSyncFavorito.SINCRONIZADO))
            }
        }
        val idsServidor = servidor.map { it.idProyecto.toInt() }.toSet()
        locales.values.filter { it.estadoSync == EstadoSyncFavorito.SINCRONIZADO && it.idProyecto !in idsServidor }
            .forEach { favoritoDao.eliminar(it.idProyecto) } // eliminado desde otro cliente (curl, Postman)
    }

    private suspend fun reconciliarEscaneos(servidor: List<EscaneoDto>) {
        val locales = escaneoDao.todos()
        val remotosLocales = locales.mapNotNull { it.remoteId }.toSet()
        for (dto in servidor) {
            if (dto.idEscaneo !in remotosLocales) {
                escaneoDao.insertar(
                    EscaneoEntity(
                        remoteId = dto.idEscaneo,
                        codigoQr = dto.codigoQr,
                        idProyecto = dto.idProyecto.toInt(),
                        fechaEscaneo = instanteAMillis(dto.fechaEscaneo, reloj()),
                        estadoSync = EstadoSyncEscaneo.SINCRONIZADO
                    )
                )
            }
        }
        val idsServidor = servidor.map { it.idEscaneo }.toSet()
        locales.filter { it.estadoSync == EstadoSyncEscaneo.SINCRONIZADO && it.remoteId != null && it.remoteId !in idsServidor }
            .forEach { escaneoDao.eliminar(it.localId) }
    }

    private suspend fun hayPendientesReintentables(): Boolean =
        solicitudDao.pendientes().any { it.errorSync == null || it.estadoSync == EstadoSyncSolicitud.PENDIENTE_ELIMINAR } ||
            favoritoDao.pendientes().isNotEmpty() ||
            escaneoDao.pendientes().isNotEmpty()

    private companion object {
        const val TAG = "VinculacionRepository"
        const val MENSAJE_NO_EXISTE = "La solicitud ya no existe en el servidor"
        const val MENSAJE_RESPONDIDA = "La solicitud ya fue respondida y no se puede editar"
    }
}
