package cl.uc.cimuce.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import cl.uc.cimuce.data.local.entity.EstadoSyncFavorito
import cl.uc.cimuce.data.local.entity.FavoritoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoritoDao {

    /** Favoritos visibles (los PENDIENTE_ELIMINAR ya no se muestran), del más reciente al más antiguo. */
    @Query("SELECT * FROM favorito WHERE estadoSync != 'PENDIENTE_ELIMINAR' ORDER BY fechaCreacion DESC, idProyecto DESC")
    fun observarVisibles(): Flow<List<FavoritoEntity>>

    @Query("SELECT * FROM favorito WHERE idProyecto = :idProyecto")
    suspend fun obtener(idProyecto: Int): FavoritoEntity?

    @Query("SELECT * FROM favorito WHERE estadoSync != 'SINCRONIZADO'")
    suspend fun pendientes(): List<FavoritoEntity>

    @Query("UPDATE favorito SET estadoSync = :estado WHERE idProyecto = :idProyecto")
    suspend fun cambiarEstado(idProyecto: Int, estado: EstadoSyncFavorito)

    @Query("SELECT * FROM favorito")
    suspend fun todos(): List<FavoritoEntity>

    @Upsert
    suspend fun guardar(favorito: FavoritoEntity)

    @Query("DELETE FROM favorito WHERE idProyecto = :idProyecto")
    suspend fun eliminar(idProyecto: Int)
}
