package cl.uc.cimuce.data.repository

import cl.uc.cimuce.data.local.dao.FavoritoDao
import cl.uc.cimuce.data.local.entity.EstadoSyncFavorito
import cl.uc.cimuce.data.local.entity.FavoritoEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Favoritos ("Mis guardados") en Room. En la Fase 3 solo son locales: cada cambio deja un estado
 * PENDIENTE_* que la Fase 4 sincronizará con ms-vinculacion.
 */
interface FavoritoRepository {
    /** Ids de proyectos guardados, del más reciente al más antiguo. */
    val favoritos: Flow<List<Int>>

    suspend fun alternar(idProyecto: Int)

    /** Agrega el favorito si no estaba visible; devuelve true si lo agregó. */
    suspend fun agregarSiFalta(idProyecto: Int): Boolean
}

class FavoritoRepositoryImpl(
    private val dao: FavoritoDao,
    private val reloj: () -> Long = System::currentTimeMillis
) : FavoritoRepository {

    override val favoritos: Flow<List<Int>> = dao.observarVisibles().map { lista -> lista.map { it.idProyecto } }

    override suspend fun alternar(idProyecto: Int) {
        val actual = dao.obtener(idProyecto)
        when (actual?.estadoSync) {
            null -> dao.guardar(FavoritoEntity(idProyecto, reloj(), EstadoSyncFavorito.PENDIENTE_AGREGAR))
            // Nunca llegó al servidor: basta con borrarlo localmente.
            EstadoSyncFavorito.PENDIENTE_AGREGAR -> dao.eliminar(idProyecto)
            // Está en el servidor: se marca para eliminarlo allá al sincronizar.
            EstadoSyncFavorito.SINCRONIZADO -> dao.cambiarEstado(idProyecto, EstadoSyncFavorito.PENDIENTE_ELIMINAR)
            // Se había quitado pero aún no se sincronizaba: vuelve a quedar como estaba en el servidor.
            EstadoSyncFavorito.PENDIENTE_ELIMINAR -> dao.cambiarEstado(idProyecto, EstadoSyncFavorito.SINCRONIZADO)
        }
    }

    override suspend fun agregarSiFalta(idProyecto: Int): Boolean {
        val actual = dao.obtener(idProyecto)
        return when (actual?.estadoSync) {
            null -> {
                dao.guardar(FavoritoEntity(idProyecto, reloj(), EstadoSyncFavorito.PENDIENTE_AGREGAR))
                true
            }
            EstadoSyncFavorito.PENDIENTE_ELIMINAR -> {
                dao.cambiarEstado(idProyecto, EstadoSyncFavorito.SINCRONIZADO)
                true
            }
            else -> false
        }
    }
}
