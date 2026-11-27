package cl.uc.cimuce.data.local.entity

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation
import cl.uc.cimuce.data.model.TipoContenido

/** Integrante con los ítems en que participa (relación N:M vía proyecto_integrante). */
data class IntegranteConProyectos(
    @Embedded val integrante: IntegranteEntity,
    @Relation(
        parentColumn = "idIntegrante",
        entityColumn = "idProyecto",
        associateBy = Junction(
            value = ProyectoIntegranteEntity::class,
            parentColumn = "idIntegrante",
            entityColumn = "idProyecto"
        )
    )
    val proyectos: List<ProyectoEntity>
)

/** Proyecto con su equipo (la UI usa la consulta ordenada; esta relación queda para consultas completas). */
data class ProyectoConIntegrantes(
    @Embedded val proyecto: ProyectoEntity,
    @Relation(
        parentColumn = "idProyecto",
        entityColumn = "idIntegrante",
        associateBy = Junction(
            value = ProyectoIntegranteEntity::class,
            parentColumn = "idProyecto",
            entityColumn = "idIntegrante"
        )
    )
    val integrantes: List<IntegranteEntity>
)

data class ConteoPorTipo(val tipoContenido: TipoContenido, val cantidad: Int)
