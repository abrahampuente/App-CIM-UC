package cl.uc.cimuce.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import cl.uc.cimuce.data.model.PerfilUsuario
import cl.uc.cimuce.data.model.TipoContenido

@Entity(
    tableName = "proyecto",
    indices = [
        Index("tipoContenido"),
        Index("areaTematica"),
        Index(value = ["codigoQr"], unique = true)
    ]
)
data class ProyectoEntity(
    @PrimaryKey val idProyecto: Int,
    val titulo: String,
    val descripcionBreve: String,
    val descripcionDetallada: String,
    val tipoContenido: TipoContenido,
    val areaTematica: String,
    val anoEjecucion: Int,
    val estadoProyecto: String,
    val imagenKey: String,
    val codigoQr: String?,
    /** Se guarda como "EMPRESA,ACADEMIA" (ver Converters). */
    val perfilesAfines: List<PerfilUsuario>,
    /** Título, área y descripciones en minúsculas y sin tildes, para el filtro de texto. */
    val textoBusqueda: String
)

@Entity(tableName = "integrante")
data class IntegranteEntity(
    @PrimaryKey val idIntegrante: Int,
    val nombreCompleto: String,
    val nombreCorto: String,
    val rolCargo: String,
    val organizacionAsociada: String
)

/** Tabla intermedia Proyecto ↔ Integrante; orden conserva el orden del equipo que entrega el backend. */
@Entity(
    tableName = "proyecto_integrante",
    primaryKeys = ["idProyecto", "idIntegrante"],
    foreignKeys = [
        ForeignKey(
            entity = ProyectoEntity::class,
            parentColumns = ["idProyecto"],
            childColumns = ["idProyecto"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = IntegranteEntity::class,
            parentColumns = ["idIntegrante"],
            childColumns = ["idIntegrante"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("idProyecto"), Index("idIntegrante")]
)
data class ProyectoIntegranteEntity(
    val idProyecto: Int,
    val idIntegrante: Int,
    val orden: Int
)

@Entity(tableName = "novedad")
data class NovedadEntity(
    @PrimaryKey val idNovedad: Int,
    val titulo: String,
    val resumen: String,
    val fecha: String,
    val imagenKey: String
)
