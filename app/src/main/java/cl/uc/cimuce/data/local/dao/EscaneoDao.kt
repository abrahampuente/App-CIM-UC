package cl.uc.cimuce.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import cl.uc.cimuce.data.local.entity.EscaneoEntity
import cl.uc.cimuce.data.local.entity.EstadoSyncEscaneo
import kotlinx.coroutines.flow.Flow

@Dao
interface EscaneoDao {

    @Query("SELECT * FROM escaneo ORDER BY fechaEscaneo DESC, localId DESC")
    fun observarTodos(): Flow<List<EscaneoEntity>>

    @Query("SELECT * FROM escaneo WHERE estadoSync = 'PENDIENTE_CREAR' ORDER BY localId")
    suspend fun pendientes(): List<EscaneoEntity>

    @Query("SELECT * FROM escaneo")
    suspend fun todos(): List<EscaneoEntity>

    @Insert
    suspend fun insertar(escaneo: EscaneoEntity): Long

    @Query("DELETE FROM escaneo WHERE localId = :localId")
    suspend fun eliminar(localId: Long)

    @Query("UPDATE escaneo SET remoteId = :remoteId, estadoSync = :estado WHERE localId = :localId")
    suspend fun marcarSincronizado(localId: Long, remoteId: Long, estado: EstadoSyncEscaneo = EstadoSyncEscaneo.SINCRONIZADO)
}
