package cl.uc.cimuce.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import cl.uc.cimuce.data.model.EstadoSolicitud
import cl.uc.cimuce.data.model.PerfilUsuario

/** Estado de sincronización de un favorito con ms-vinculacion. */
enum class EstadoSyncFavorito { SINCRONIZADO, PENDIENTE_AGREGAR, PENDIENTE_ELIMINAR }

/** Estado de sincronización de una solicitud con ms-vinculacion. */
enum class EstadoSyncSolicitud { SINCRONIZADO, PENDIENTE_CREAR, PENDIENTE_ACTUALIZAR, PENDIENTE_ELIMINAR }

/** Estado de sincronización de un escaneo (solo se crean). */
enum class EstadoSyncEscaneo { SINCRONIZADO, PENDIENTE_CREAR }

/** Un favorito por proyecto en este dispositivo. Sin FK al catálogo: reemplazar el catálogo no borra favoritos. */
@Entity(tableName = "favorito", indices = [Index("estadoSync")])
data class FavoritoEntity(
    @PrimaryKey val idProyecto: Int,
    /** epoch millis */
    val fechaCreacion: Long,
    val estadoSync: EstadoSyncFavorito
)

@Entity(
    tableName = "solicitud",
    indices = [Index(value = ["remoteId"], unique = true), Index("estadoSync")]
)
data class SolicitudEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    /** idSolicitud en ms-vinculacion; null mientras no se ha creado en el servidor. */
    val remoteId: Long? = null,
    val nombre: String,
    val organizacion: String,
    val email: String,
    val perfil: PerfilUsuario,
    val mensaje: String,
    val idProyecto: Int? = null,
    val estado: EstadoSolicitud = EstadoSolicitud.PENDIENTE,
    val dispositivoId: String,
    /** epoch millis */
    val fechaCreacion: Long,
    val fechaActualizacion: Long,
    val estadoSync: EstadoSyncSolicitud,
    /** Mensaje del último rechazo del servidor (400/404); null si no hay nada que corregir. (v2) */
    val errorSync: String? = null,
    /** Errores por campo del backend ({"email": "debe ser un email válido"}). (v2) */
    @ColumnInfo(defaultValue = "{}") val camposError: Map<String, String> = emptyMap(),
    /**
     * Clave de idempotencia (UUID) que se genera al crear la fila y viaja en cada POST: si un timeout ocurre después
     * de que el servidor guardó, el reintento recibe la misma solicitud (200) en vez de crear un duplicado. (v3)
     */
    val idCliente: String? = null
)

@Entity(
    tableName = "escaneo",
    indices = [Index(value = ["remoteId"], unique = true), Index("estadoSync")]
)
data class EscaneoEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    val remoteId: Long? = null,
    val codigoQr: String,
    val idProyecto: Int,
    /** epoch millis */
    val fechaEscaneo: Long,
    val estadoSync: EstadoSyncEscaneo
)
