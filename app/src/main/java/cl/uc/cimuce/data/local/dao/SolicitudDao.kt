package cl.uc.cimuce.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import cl.uc.cimuce.data.local.entity.SolicitudEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SolicitudDao {

    @Query("SELECT * FROM solicitud WHERE estadoSync != 'PENDIENTE_ELIMINAR' ORDER BY fechaCreacion DESC, localId DESC")
    fun observarVisibles(): Flow<List<SolicitudEntity>>

    @Query("SELECT * FROM solicitud WHERE localId = :localId")
    fun observarPorLocalId(localId: Long): Flow<SolicitudEntity?>

    @Query("SELECT * FROM solicitud WHERE localId = :localId")
    suspend fun obtener(localId: Long): SolicitudEntity?

    @Query("SELECT * FROM solicitud WHERE remoteId = :remoteId")
    suspend fun obtenerPorRemoteId(remoteId: Long): SolicitudEntity?

    @Query("SELECT * FROM solicitud WHERE estadoSync != 'SINCRONIZADO' ORDER BY localId")
    suspend fun pendientes(): List<SolicitudEntity>

    @Query("SELECT * FROM solicitud")
    suspend fun todas(): List<SolicitudEntity>

    @Insert
    suspend fun insertar(solicitud: SolicitudEntity): Long

    @Insert
    suspend fun insertarTodas(solicitudes: List<SolicitudEntity>)

    @Update
    suspend fun actualizar(solicitud: SolicitudEntity)

    @Query("DELETE FROM solicitud WHERE localId = :localId")
    suspend fun eliminar(localId: Long)
}
