package cl.uc.cimuce.testutil

import cl.uc.cimuce.data.model.Integrante
import cl.uc.cimuce.data.model.Novedad
import cl.uc.cimuce.data.model.PerfilUsuario
import cl.uc.cimuce.data.model.Proyecto
import cl.uc.cimuce.data.model.ProyectoIntegrante
import cl.uc.cimuce.data.model.TipoContenido
import cl.uc.cimuce.data.remote.ApiError
import cl.uc.cimuce.data.remote.Resultado
import cl.uc.cimuce.data.remote.TipoError
import cl.uc.cimuce.data.repository.CatalogoRepository
import cl.uc.cimuce.data.repository.EstadoCatalogo
import cl.uc.cimuce.data.repository.OrigenDatos
import cl.uc.cimuce.data.seed.SeedLocal
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * CatalogoRepository en memoria para los tests de ViewModels: los datos (por defecto, el seed local) y el
 * estado se controlan desde el test, igual que lo haría Room + el refresco real.
 */
class CatalogoFalso(
    proyectos: List<Proyecto> = SeedLocal.proyectos(),
    integrantes: List<Integrante> = SeedLocal.integrantes(),
    relaciones: List<ProyectoIntegrante> = SeedLocal.relaciones(),
    novedades: List<Novedad> = SeedLocal.novedades()
) : CatalogoRepository {

    val proyectos = MutableStateFlow(proyectos)
    val integrantes = MutableStateFlow(integrantes)
    val relaciones = MutableStateFlow(relaciones)
    val novedades = MutableStateFlow(novedades)
    override val estado = MutableStateFlow(EstadoCatalogo(origen = OrigenDatos.SERVIDOR))

    /** Filtros con que se llamó a observarFiltrados, en orden. */
    val filtrosPedidos = mutableListOf<Triple<TipoContenido?, String?, String>>()
    var refrescos = 0
        private set

    /** Si no es null, refrescar() espera a que el test lo complete (para ver estados intermedios). */
    var bloqueoRefresco: CompletableDeferred<Resultado<Unit>>? = null
    var resultadoRefresco: Resultado<Unit> = Resultado.Exito(Unit)

    fun vaciar() {
        proyectos.value = emptyList(); integrantes.value = emptyList(); relaciones.value = emptyList(); novedades.value = emptyList()
    }

    fun sinConexion(origen: OrigenDatos = OrigenDatos.CACHE) {
        estado.value = EstadoCatalogo(ultimoError = ApiError(TipoError.SIN_CONEXION, "Sin conexión con el servidor"), origen = origen)
    }

    override fun observarTodos(): Flow<List<Proyecto>> = proyectos

    override fun observarFiltrados(tipo: TipoContenido?, area: String?, texto: String): Flow<List<Proyecto>> {
        filtrosPedidos += Triple(tipo, area, texto)
        return proyectos.map { lista ->
            lista.filter { p ->
                (tipo == null || p.tipoContenido == tipo) && (area == null || p.areaTematica == area) &&
                    (texto.isBlank() || p.titulo.contains(texto, ignoreCase = true))
            }
        }
    }

    override fun observarProyecto(idProyecto: Int): Flow<Proyecto?> = proyectos.map { l -> l.find { it.idProyecto == idProyecto } }

    override fun observarConteos(): Flow<Map<TipoContenido, Int>> = proyectos.map { l ->
        TipoContenido.entries.associateWith { t -> l.count { it.tipoContenido == t } }
    }

    override fun observarRecientes(limite: Int) = proyectos.map { l ->
        l.filter { it.tipoContenido == TipoContenido.PROYECTO }.sortedByDescending { it.anoEjecucion }.take(limite)
    }

    override fun observarRecomendados(perfil: PerfilUsuario) = proyectos.map { l -> l.filter { perfil in it.perfilesAfines } }

    override fun observarIntegrantesDe(idProyecto: Int): Flow<List<Integrante>> = combine(relaciones, integrantes) { rel, ints ->
        rel.filter { it.idProyecto == idProyecto }.mapNotNull { r -> ints.find { it.idIntegrante == r.idIntegrante } }
    }

    override fun observarProyectosDeIntegrante(idIntegrante: Int): Flow<List<Proyecto>> = combine(relaciones, proyectos) { rel, ps ->
        rel.filter { it.idIntegrante == idIntegrante }.mapNotNull { r -> ps.find { it.idProyecto == r.idProyecto } }
    }

    override fun observarNovedades(): Flow<List<Novedad>> = novedades

    override suspend fun refrescar(): Resultado<Unit> {
        refrescos++
        return bloqueoRefresco?.await() ?: resultadoRefresco
    }

    override suspend fun buscarPorCodigoQr(codigoQr: String): Resultado<Proyecto> =
        proyectos.value.find { it.codigoQr.equals(codigoQr, ignoreCase = true) }?.let { Resultado.Exito(it) }
            ?: Resultado.Error(ApiError(TipoError.NO_ENCONTRADO, "No existe"))
}
