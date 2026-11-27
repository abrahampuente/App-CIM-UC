package cl.uc.cimuce.data.repository

import cl.uc.cimuce.data.local.dao.CatalogoDao
import cl.uc.cimuce.data.local.entity.IntegranteConProyectos
import cl.uc.cimuce.data.mapper.aEntity
import cl.uc.cimuce.data.model.PerfilUsuario
import cl.uc.cimuce.data.model.TipoContenido
import cl.uc.cimuce.data.prefs.PreferenciasRepository
import cl.uc.cimuce.data.remote.CatalogoApi
import cl.uc.cimuce.data.remote.ClienteRed
import cl.uc.cimuce.data.remote.Resultado
import cl.uc.cimuce.data.remote.TipoError
import cl.uc.cimuce.data.remote.dto.ProyectoDto
import cl.uc.cimuce.data.seed.SeedLocal
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Los Flows que observa la UI: Room → dominio, con los parámetros correctos hacia el DAO. */
@OptIn(ExperimentalCoroutinesApi::class)
class CatalogoRepositoryFlowsTest {

    private val dao = mockk<CatalogoDao>()
    private val api = mockk<CatalogoApi>()
    private val repo = CatalogoRepositoryImpl(
        api = api, dao = dao, preferencias = mockk<PreferenciasRepository>(), seed = SeedLocal,
        json = ClienteRed.json, io = UnconfinedTestDispatcher()
    )
    private val entidades = SeedLocal.proyectos().map { it.aEntity() }

    @Test
    fun dadoElCatalogoEnRoom_cuandoSeObservaTodoYNovedades_entoncesLlegaMapeadoAlDominio() = runTest {
        every { dao.observarTodos() } returns flowOf(entidades)
        every { dao.observarNovedades() } returns flowOf(SeedLocal.novedades().map { it.aEntity() })

        assertEquals(SeedLocal.proyectos(), repo.observarTodos().first())
        assertEquals(SeedLocal.novedades(), repo.observarNovedades().first())
    }

    @Test
    fun dadoUnPerfilYUnLimite_cuandoSeObservanRecomendadosYRecientes_entoncesSePasanAlDao() = runTest {
        every { dao.observarRecomendados("SECTOR_PUBLICO") } returns flowOf(entidades.take(2))
        every { dao.observarRecientes(TipoContenido.PROYECTO, 3) } returns flowOf(entidades.take(3))

        assertEquals(2, repo.observarRecomendados(PerfilUsuario.SECTOR_PUBLICO).first().size)
        assertEquals(3, repo.observarRecientes(3).first().size)
    }

    @Test
    fun dadoUnIntegrante_cuandoSeObservanSusProyectos_entoncesVienenOrdenadosPorId() = runTest {
        val integrante = SeedLocal.integrantes().first().aEntity()
        every { dao.observarIntegranteConProyectos(1) } returns
            flowOf(IntegranteConProyectos(integrante, listOf(entidades[9], entidades[2], entidades[5])))
        every { dao.observarIntegranteConProyectos(99) } returns flowOf(null)
        every { dao.observarIntegrantesDe(1) } returns flowOf(listOf(integrante))

        assertEquals(listOf(3, 6, 10), repo.observarProyectosDeIntegrante(1).first().map { it.idProyecto })
        assertTrue("integrante inexistente → lista vacía", repo.observarProyectosDeIntegrante(99).first().isEmpty())
        assertEquals(SeedLocal.integrantes().first(), repo.observarIntegrantesDe(1).first().single())
    }

    @Test
    fun dadoUnQrQueElServidorDevuelveConUnTipoDesconocido_cuandoSeBusca_entoncesNoEncontradoYNoSeGuarda() = runTest {
        coEvery { dao.obtenerPorCodigoQr("CIMUC-P-050") } returns null
        coEvery { api.proyectoPorQr("CIMUC-P-050") } returns ProyectoDto(
            50, "T", "B", "D", "TIPO_FUTURO", "Sustentabilidad", 2026, "En curso", "img_madera_1", "CIMUC-P-050", listOf("EMPRESA")
        )

        val r = repo.buscarPorCodigoQr("CIMUC-P-050")

        assertEquals(TipoError.NO_ENCONTRADO, (r as Resultado.Error).error.tipo)
        coVerify(exactly = 0) { dao.guardarProyecto(any()) }
    }
}
