package cl.uc.cimuce.data.sync

import cl.uc.cimuce.data.local.dao.EscaneoDao
import cl.uc.cimuce.data.local.dao.FavoritoDao
import cl.uc.cimuce.data.local.dao.SolicitudDao
import cl.uc.cimuce.data.local.entity.EscaneoEntity
import cl.uc.cimuce.data.local.entity.EstadoSyncEscaneo
import cl.uc.cimuce.data.local.entity.EstadoSyncFavorito
import cl.uc.cimuce.data.local.entity.EstadoSyncSolicitud
import cl.uc.cimuce.data.local.entity.FavoritoEntity
import cl.uc.cimuce.data.local.entity.SolicitudEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** DAOs en memoria con la misma semántica que las consultas de Room (para verificar el estado final). */
class FakeSolicitudDao : SolicitudDao {
    val filas = MutableStateFlow<Map<Long, SolicitudEntity>>(emptyMap())
    private var siguiente = 1L

    override fun observarVisibles(): Flow<List<SolicitudEntity>> = filas.map { m ->
        m.values.filter { it.estadoSync != EstadoSyncSolicitud.PENDIENTE_ELIMINAR }.sortedByDescending { it.fechaCreacion }
    }
    override fun observarPorLocalId(localId: Long): Flow<SolicitudEntity?> = filas.map { it[localId] }
    override suspend fun obtener(localId: Long) = filas.value[localId]
    override suspend fun obtenerPorRemoteId(remoteId: Long) = filas.value.values.find { it.remoteId == remoteId }
    override suspend fun pendientes() = filas.value.values.filter { it.estadoSync != EstadoSyncSolicitud.SINCRONIZADO }.sortedBy { it.localId }
    override suspend fun todas() = filas.value.values.toList()
    override suspend fun insertar(solicitud: SolicitudEntity): Long {
        val id = if (solicitud.localId == 0L) siguiente++ else solicitud.localId
        siguiente = maxOf(siguiente, id + 1) // como AUTOINCREMENT: nunca reutiliza un id
        filas.update { it + (id to solicitud.copy(localId = id)) }
        return id
    }
    override suspend fun insertarTodas(solicitudes: List<SolicitudEntity>) = solicitudes.forEach { insertar(it) }
    override suspend fun actualizar(solicitud: SolicitudEntity) = filas.update { it + (solicitud.localId to solicitud) }
    override suspend fun eliminar(localId: Long) = filas.update { it - localId }
}

class FakeFavoritoDao : FavoritoDao {
    val filas = MutableStateFlow<Map<Int, FavoritoEntity>>(emptyMap())

    override fun observarVisibles(): Flow<List<FavoritoEntity>> = filas.map { m ->
        m.values.filter { it.estadoSync != EstadoSyncFavorito.PENDIENTE_ELIMINAR }.sortedByDescending { it.fechaCreacion }
    }
    override suspend fun obtener(idProyecto: Int) = filas.value[idProyecto]
    override suspend fun pendientes() = filas.value.values.filter { it.estadoSync != EstadoSyncFavorito.SINCRONIZADO }
    override suspend fun todos() = filas.value.values.toList()
    override suspend fun cambiarEstado(idProyecto: Int, estado: EstadoSyncFavorito) =
        filas.update { m -> m[idProyecto]?.let { m + (idProyecto to it.copy(estadoSync = estado)) } ?: m }
    override suspend fun guardar(favorito: FavoritoEntity) = filas.update { it + (favorito.idProyecto to favorito) }
    override suspend fun eliminar(idProyecto: Int) = filas.update { it - idProyecto }
}

class FakeEscaneoDao : EscaneoDao {
    val filas = MutableStateFlow<Map<Long, EscaneoEntity>>(emptyMap())
    private var siguiente = 1L

    override fun observarTodos(): Flow<List<EscaneoEntity>> = filas.map { it.values.toList() }
    override suspend fun pendientes() = filas.value.values.filter { it.estadoSync == EstadoSyncEscaneo.PENDIENTE_CREAR }.sortedBy { it.localId }
    override suspend fun todos() = filas.value.values.toList()
    override suspend fun insertar(escaneo: EscaneoEntity): Long {
        val id = if (escaneo.localId == 0L) siguiente++ else escaneo.localId
        siguiente = maxOf(siguiente, id + 1)
        filas.update { it + (id to escaneo.copy(localId = id)) }
        return id
    }
    override suspend fun eliminar(localId: Long) = filas.update { it - localId }
    override suspend fun marcarSincronizado(localId: Long, remoteId: Long, estado: EstadoSyncEscaneo) =
        filas.update { m -> m[localId]?.let { m + (localId to it.copy(remoteId = remoteId, estadoSync = estado)) } ?: m }
}

/** Ejecuta el bloque sin transacción real. */
object SinTransaccion : Transaccionador {
    override suspend fun <R> ejecutar(bloque: suspend () -> R): R = bloque()
}
