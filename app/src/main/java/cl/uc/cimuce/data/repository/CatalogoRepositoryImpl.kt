package cl.uc.cimuce.data.repository

import cl.uc.cimuce.data.remote.TipoError
import cl.uc.cimuce.data.remote.ApiError
import android.util.Log
import cl.uc.cimuce.data.local.dao.CatalogoDao
import cl.uc.cimuce.data.local.entity.ProyectoIntegranteEntity
import cl.uc.cimuce.data.mapper.aDominio
import cl.uc.cimuce.data.mapper.aEntities
import cl.uc.cimuce.data.mapper.aEntity
import cl.uc.cimuce.data.model.Integrante
import cl.uc.cimuce.data.model.Novedad
import cl.uc.cimuce.data.model.PerfilUsuario
import cl.uc.cimuce.data.model.Proyecto
import cl.uc.cimuce.data.model.TipoContenido
import cl.uc.cimuce.data.prefs.PreferenciasRepository
import cl.uc.cimuce.data.remote.CatalogoApi
import cl.uc.cimuce.data.remote.Resultado
import cl.uc.cimuce.data.remote.dto.IntegranteDto
import cl.uc.cimuce.data.remote.dto.NovedadDto
import cl.uc.cimuce.data.remote.dto.ProyectoDto
import cl.uc.cimuce.data.remote.dto.RelacionDto
import cl.uc.cimuce.data.remote.llamar
import cl.uc.cimuce.data.seed.FuenteSeed
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class CatalogoRepositoryImpl(
    private val api: CatalogoApi,
    private val dao: CatalogoDao,
    private val preferencias: PreferenciasRepository,
    private val seed: FuenteSeed,
    private val json: Json,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val reloj: () -> Long = System::currentTimeMillis
) : CatalogoRepository {

    private val _estado = MutableStateFlow(EstadoCatalogo())
    override val estado: StateFlow<EstadoCatalogo> = _estado.asStateFlow()

    /** Evita dos refrescos simultáneos (apertura + recuperación de red + pull-to-refresh). */
    private val mutex = Mutex()

    override fun observarTodos() = dao.observarTodos().aProyectos()

    override fun observarFiltrados(tipo: TipoContenido?, area: String?, texto: String): Flow<List<Proyecto>> =
        dao.observarFiltrados(tipo, area, cl.uc.cimuce.data.util.normalizarTexto(texto)).aProyectos()

    override fun observarProyecto(idProyecto: Int): Flow<Proyecto?> =
        dao.observarPorId(idProyecto).map { it?.aDominio() }.flowOn(io)

    override fun observarPorTipo(tipo: TipoContenido) = dao.observarPorTipo(tipo).aProyectos()

    override fun observarConteos(): Flow<Map<TipoContenido, Int>> = dao.observarConteoPorTipo().map { conteos ->
        TipoContenido.entries.associateWith { tipo -> conteos.find { it.tipoContenido == tipo }?.cantidad ?: 0 }
    }.flowOn(io)

    override fun observarRecientes(limite: Int) = dao.observarRecientes(TipoContenido.PROYECTO, limite).aProyectos()

    override fun observarRecomendados(perfil: PerfilUsuario) = dao.observarRecomendados(perfil.name).aProyectos()

    override fun observarIntegrantesDe(idProyecto: Int): Flow<List<Integrante>> =
        dao.observarIntegrantesDe(idProyecto).map { lista -> lista.map { it.aDominio() } }.flowOn(io)

    override fun observarProyectosDeIntegrante(idIntegrante: Int): Flow<List<Proyecto>> =
        dao.observarIntegranteConProyectos(idIntegrante).map { relacion ->
            relacion?.proyectos.orEmpty().sortedBy { it.idProyecto }.map { it.aDominio() }
        }.flowOn(io)

    override fun observarNovedades(): Flow<List<Novedad>> =
        dao.observarNovedades().map { lista -> lista.map { it.aDominio() } }.flowOn(io)

    override suspend fun refrescar(): Resultado<Unit> = mutex.withLock {
        _estado.update { it.copy(refrescando = true) }
        when (val resultado = llamar(json) { descargar() }) {
            is Resultado.Exito -> {
                guardar(resultado.datos)
                preferencias.registrarSincronizacion(reloj())
                _estado.value = EstadoCatalogo(origen = OrigenDatos.SERVIDOR)
                Resultado.Exito(Unit)
            }

            is Resultado.Error -> {
                val usarSeed = dao.contarProyectos() == 0
                if (usarSeed) cargarSeed()
                Log.w(TAG, "No se pudo refrescar el catálogo: ${resultado.error.mensaje} (seed=$usarSeed)")
                _estado.update { anterior ->
                    EstadoCatalogo(
                        refrescando = false,
                        ultimoError = resultado.error,
                        origen = when {
                            usarSeed -> OrigenDatos.SEED
                            anterior.origen == OrigenDatos.DESCONOCIDO -> OrigenDatos.CACHE
                            else -> anterior.origen
                        }
                    )
                }
                resultado
            }
        }
    }

    override suspend fun buscarPorCodigoQr(codigoQr: String): Resultado<Proyecto> {
        dao.obtenerPorCodigoQr(codigoQr)?.let { return Resultado.Exito(it.aDominio()) }
        return when (val r = llamar(json) { api.proyectoPorQr(codigoQr) }) {
            is Resultado.Error -> r
            is Resultado.Exito -> {
                val entidad = r.datos.aEntity()
                    ?: return Resultado.Error(ApiError(TipoError.NO_ENCONTRADO, "El código $codigoQr no corresponde a un proyecto"))
                dao.guardarProyecto(entidad)
                Resultado.Exito(entidad.aDominio())
            }
        }
    }

    /** 4 GET en paralelo: proyectos, integrantes, relaciones (con su orden) y novedades. */
    private suspend fun descargar(): CatalogoRemoto = withContext(io) {
        coroutineScope {
            val proyectos = async { api.proyectos() }
            val integrantes = async { api.integrantes() }
            val relaciones = async { api.relaciones() }
            val novedades = async { api.novedades() }
            CatalogoRemoto(proyectos.await(), integrantes.await(), relaciones.await(), novedades.await())
        }
    }

    private suspend fun guardar(remoto: CatalogoRemoto) {
        val proyectos = remoto.proyectos.mapNotNull { it.aEntity() }
        val integrantes = remoto.integrantes.map { it.aEntity() }
        val idsProyectos = proyectos.map { it.idProyecto }.toSet()
        val idsIntegrantes = integrantes.map { it.idIntegrante }.toSet()
        val relaciones = remoto.relaciones
            .map { ProyectoIntegranteEntity(it.idProyecto.toInt(), it.idIntegrante.toInt(), it.orden) }
            .filter { it.idProyecto in idsProyectos && it.idIntegrante in idsIntegrantes } // respeta las FK
        dao.reemplazarCatalogo(proyectos, integrantes, relaciones, remoto.novedades.map { it.aEntity() })
    }

    private suspend fun cargarSeed() {
        dao.reemplazarCatalogo(
            proyectos = seed.proyectos().map { it.aEntity() },
            integrantes = seed.integrantes().map { it.aEntity() },
            relaciones = seed.relaciones().aEntities(),
            novedades = seed.novedades().map { it.aEntity() }
        )
    }

    private fun Flow<List<cl.uc.cimuce.data.local.entity.ProyectoEntity>>.aProyectos(): Flow<List<Proyecto>> =
        map { lista -> lista.map { it.aDominio() } }.flowOn(io)

    private data class CatalogoRemoto(
        val proyectos: List<ProyectoDto>,
        val integrantes: List<IntegranteDto>,
        val relaciones: List<RelacionDto>,
        val novedades: List<NovedadDto>
    )

    private companion object {
        const val TAG = "CatalogoRepository"
    }
}
