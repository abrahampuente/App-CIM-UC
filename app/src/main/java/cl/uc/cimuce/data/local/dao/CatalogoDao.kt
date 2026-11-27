package cl.uc.cimuce.data.local.dao

import androidx.room.Upsert
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import cl.uc.cimuce.data.local.entity.ConteoPorTipo
import cl.uc.cimuce.data.local.entity.IntegranteConProyectos
import cl.uc.cimuce.data.local.entity.IntegranteEntity
import cl.uc.cimuce.data.local.entity.NovedadEntity
import cl.uc.cimuce.data.local.entity.ProyectoConIntegrantes
import cl.uc.cimuce.data.local.entity.ProyectoEntity
import cl.uc.cimuce.data.local.entity.ProyectoIntegranteEntity
import cl.uc.cimuce.data.model.TipoContenido
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogoDao {

    @Query("SELECT * FROM proyecto ORDER BY idProyecto")
    fun observarTodos(): Flow<List<ProyectoEntity>>

    /**
     * Filtro combinado (Req F1). tipo y área nulos no filtran; texto ya viene normalizado
     * (minúsculas, sin tildes). instr() evita que % o _ del usuario actúen como comodines.
     */
    @Query(
        """
        SELECT * FROM proyecto
        WHERE (:tipo IS NULL OR tipoContenido = :tipo)
          AND (:area IS NULL OR areaTematica = :area)
          AND (:texto = '' OR instr(textoBusqueda, :texto) > 0)
        ORDER BY idProyecto
        """
    )
    fun observarFiltrados(tipo: TipoContenido?, area: String?, texto: String): Flow<List<ProyectoEntity>>

    @Query("SELECT * FROM proyecto WHERE idProyecto = :id")
    fun observarPorId(id: Int): Flow<ProyectoEntity?>

    @Query("SELECT * FROM proyecto WHERE tipoContenido = :tipo ORDER BY idProyecto")
    fun observarPorTipo(tipo: TipoContenido): Flow<List<ProyectoEntity>>

    @Query("SELECT tipoContenido, COUNT(*) AS cantidad FROM proyecto GROUP BY tipoContenido")
    fun observarConteoPorTipo(): Flow<List<ConteoPorTipo>>

    /** Más recientes por año; a igual año, por id (mismo orden que el repositorio en memoria original). */
    @Query("SELECT * FROM proyecto WHERE tipoContenido = :tipo ORDER BY anoEjecucion DESC, idProyecto ASC LIMIT :limite")
    fun observarRecientes(tipo: TipoContenido, limite: Int): Flow<List<ProyectoEntity>>

    /** perfilesAfines se guarda como "EMPRESA,ACADEMIA": se busca el perfil entre comas. */
    @Query("SELECT * FROM proyecto WHERE instr(',' || perfilesAfines || ',', ',' || :perfil || ',') > 0 ORDER BY idProyecto")
    fun observarRecomendados(perfil: String): Flow<List<ProyectoEntity>>

    @Query(
        """
        SELECT i.* FROM integrante i
        INNER JOIN proyecto_integrante pi ON pi.idIntegrante = i.idIntegrante
        WHERE pi.idProyecto = :idProyecto
        ORDER BY pi.orden
        """
    )
    fun observarIntegrantesDe(idProyecto: Int): Flow<List<IntegranteEntity>>

    @Transaction
    @Query("SELECT * FROM integrante WHERE idIntegrante = :idIntegrante")
    fun observarIntegranteConProyectos(idIntegrante: Int): Flow<IntegranteConProyectos?>

    @Transaction
    @Query("SELECT * FROM proyecto WHERE idProyecto = :idProyecto")
    fun observarProyectoConIntegrantes(idProyecto: Int): Flow<ProyectoConIntegrantes?>

    @Query("SELECT * FROM novedad ORDER BY idNovedad")
    fun observarNovedades(): Flow<List<NovedadEntity>>

    @Query("SELECT * FROM proyecto WHERE codigoQr = :codigoQr COLLATE NOCASE LIMIT 1")
    suspend fun obtenerPorCodigoQr(codigoQr: String): ProyectoEntity?

    /** Upsert (no REPLACE): reemplazar borraría en cascada las relaciones del proyecto. */
    @Upsert
    suspend fun guardarProyecto(proyecto: ProyectoEntity)

    @Query("SELECT COUNT(*) FROM proyecto")
    suspend fun contarProyectos(): Int

    @Query("DELETE FROM proyecto_integrante")
    suspend fun borrarRelaciones()

    @Query("DELETE FROM proyecto")
    suspend fun borrarProyectos()

    @Query("DELETE FROM integrante")
    suspend fun borrarIntegrantes()

    @Query("DELETE FROM novedad")
    suspend fun borrarNovedades()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarProyectos(proyectos: List<ProyectoEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarIntegrantes(integrantes: List<IntegranteEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarRelaciones(relaciones: List<ProyectoIntegranteEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarNovedades(novedades: List<NovedadEntity>)

    /**
     * Reemplaza todo el catálogo en una sola transacción: lo que el servidor eliminó desaparece
     * y la UI (que observa Flows) recibe un único cambio consistente.
     */
    @Transaction
    suspend fun reemplazarCatalogo(
        proyectos: List<ProyectoEntity>,
        integrantes: List<IntegranteEntity>,
        relaciones: List<ProyectoIntegranteEntity>,
        novedades: List<NovedadEntity>
    ) {
        borrarRelaciones()
        borrarProyectos()
        borrarIntegrantes()
        borrarNovedades()
        insertarProyectos(proyectos)
        insertarIntegrantes(integrantes)
        insertarRelaciones(relaciones)
        insertarNovedades(novedades)
    }
}
