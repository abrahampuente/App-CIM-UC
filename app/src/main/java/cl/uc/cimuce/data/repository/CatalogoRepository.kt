package cl.uc.cimuce.data.repository

import cl.uc.cimuce.data.model.Integrante
import cl.uc.cimuce.data.model.Novedad
import cl.uc.cimuce.data.model.PerfilUsuario
import cl.uc.cimuce.data.model.Proyecto
import cl.uc.cimuce.data.model.TipoContenido
import cl.uc.cimuce.data.remote.ApiError
import cl.uc.cimuce.data.remote.Resultado
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** De dónde vienen los datos que muestra la UI en este momento. */
enum class OrigenDatos { DESCONOCIDO, SERVIDOR, CACHE, SEED }

/** Estado del último refresco del catálogo; ultimoError != null → banner "Sin conexión". */
data class EstadoCatalogo(
    val refrescando: Boolean = false,
    val ultimoError: ApiError? = null,
    val origen: OrigenDatos = OrigenDatos.DESCONOCIDO
) {
    val sinConexion: Boolean get() = ultimoError != null

    /** Aún no hay datos ni un resultado definitivo del primer refresco. */
    val esperandoPrimeraCarga: Boolean get() = refrescando || origen == OrigenDatos.DESCONOCIDO
}

/**
 * Catálogo offline-first: la UI observa Flows de Room; [refrescar] descarga del backend y reemplaza las tablas.
 * Si Room está vacío y la API falla, se carga el seed local para que la app nunca quede vacía.
 */
interface CatalogoRepository {
    val estado: StateFlow<EstadoCatalogo>

    fun observarTodos(): Flow<List<Proyecto>>
    fun observarFiltrados(tipo: TipoContenido?, area: String?, texto: String): Flow<List<Proyecto>>
    fun observarProyecto(idProyecto: Int): Flow<Proyecto?>
    fun observarPorTipo(tipo: TipoContenido): Flow<List<Proyecto>>
    fun observarConteos(): Flow<Map<TipoContenido, Int>>
    fun observarRecientes(limite: Int): Flow<List<Proyecto>>
    fun observarRecomendados(perfil: PerfilUsuario): Flow<List<Proyecto>>
    fun observarIntegrantesDe(idProyecto: Int): Flow<List<Integrante>>
    fun observarProyectosDeIntegrante(idIntegrante: Int): Flow<List<Proyecto>>
    fun observarNovedades(): Flow<List<Novedad>>

    suspend fun refrescar(): Resultado<Unit>

    /**
     * Proyecto de un código QR del Modo Feria: primero en Room (funciona sin conexión); si no está,
     * GET /api/v1/proyectos/qr/{codigo} y se guarda en Room. 404 → Error NO_ENCONTRADO.
     */
    suspend fun buscarPorCodigoQr(codigoQr: String): Resultado<Proyecto>
}
