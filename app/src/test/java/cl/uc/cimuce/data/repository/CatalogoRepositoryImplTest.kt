package cl.uc.cimuce.data.repository

import cl.uc.cimuce.data.local.dao.CatalogoDao
import cl.uc.cimuce.data.local.entity.ConteoPorTipo
import cl.uc.cimuce.data.local.entity.IntegranteEntity
import cl.uc.cimuce.data.local.entity.NovedadEntity
import cl.uc.cimuce.data.local.entity.ProyectoEntity
import cl.uc.cimuce.data.local.entity.ProyectoIntegranteEntity
import cl.uc.cimuce.data.model.PerfilUsuario
import cl.uc.cimuce.data.model.TipoContenido
import cl.uc.cimuce.data.prefs.PreferenciasRepository
import cl.uc.cimuce.data.remote.CatalogoApi
import cl.uc.cimuce.data.remote.ClienteRed
import cl.uc.cimuce.data.remote.Resultado
import cl.uc.cimuce.data.remote.TipoError
import cl.uc.cimuce.data.remote.dto.IntegranteDto
import cl.uc.cimuce.data.remote.dto.NovedadDto
import cl.uc.cimuce.data.remote.dto.ProyectoDto
import cl.uc.cimuce.data.remote.dto.RelacionDto
import cl.uc.cimuce.data.seed.SeedLocal
import io.mockk.coEvery
import io.mockk.coJustRun
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogoRepositoryImplTest {

    private val api = mockk<CatalogoApi>()
    private val dao = mockk<CatalogoDao>()
    private val preferencias = mockk<PreferenciasRepository>()
    private lateinit var repo: CatalogoRepositoryImpl

    private val proyectos = slot<List<ProyectoEntity>>()
    private val integrantes = slot<List<IntegranteEntity>>()
    private val relaciones = slot<List<ProyectoIntegranteEntity>>()
    private val novedades = slot<List<NovedadEntity>>()

    private fun proyectoDto(id: Long, tipo: String = "PROYECTO", qr: String? = "CIMUC-P-00$id") = ProyectoDto(
        idProyecto = id,
        titulo = "Uniones Mecánicas en Zonas Sísmicas $id",
        descripcionBreve = "Breve",
        descripcionDetallada = "Detalle con Construcción",
        tipoContenido = tipo,
        areaTematica = "Ingeniería Estructural",
        anoEjecucion = 2024,
        estadoProyecto = "En curso",
        imagenKey = "img_madera_3",
        codigoQr = qr,
        perfilesAfines = listOf("EMPRESA", "ACADEMIA", "DESCONOCIDO")
    )

    private fun integranteDto(id: Long) = IntegranteDto(id, "Persona $id", "P$id", "Rol", "Org")

    @Before
    fun preparar() {
        repo = CatalogoRepositoryImpl(
            api = api,
            dao = dao,
            preferencias = preferencias,
            seed = SeedLocal,
            json = ClienteRed.json,
            io = UnconfinedTestDispatcher(),
            reloj = { 1_700_000_000_000L }
        )
        coJustRun { dao.reemplazarCatalogo(capture(proyectos), capture(integrantes), capture(relaciones), capture(novedades)) }
        coJustRun { preferencias.registrarSincronizacion(any()) }
    }

    @Test
    fun `online - descarga todo y reemplaza el catalogo en Room`() = runTest {
        coEvery { api.proyectos() } returns listOf(proyectoDto(1), proyectoDto(2, tipo = "TIPO_NUEVO"), proyectoDto(3, "PUBLICACION", null))
        coEvery { api.integrantes() } returns listOf(integranteDto(1), integranteDto(2))
        coEvery { api.novedades() } returns listOf(NovedadDto(1, "Novedad", "Resumen", "Junio 2026", "img_madera_9"))
        coEvery { api.relaciones() } returns listOf(
            RelacionDto(1, 2, 0), RelacionDto(1, 1, 1), RelacionDto(2, 1, 0), RelacionDto(3, 1, 0), RelacionDto(3, 99, 1)
        )

        val resultado = repo.refrescar()

        assertTrue(resultado is Resultado.Exito)
        // El tipo desconocido se omite en vez de romper la app.
        assertEquals(listOf(1, 3), proyectos.captured.map { it.idProyecto })
        val p1 = proyectos.captured.first()
        assertEquals("CIMUC-P-001", p1.codigoQr)
        assertEquals(listOf(PerfilUsuario.EMPRESA, PerfilUsuario.ACADEMIA), p1.perfilesAfines)
        assertTrue("textoBusqueda normalizado", p1.textoBusqueda.contains("uniones mecanicas en zonas sismicas"))
        assertTrue(p1.textoBusqueda.contains("construccion"))
        // Orden del equipo conservado y relaciones sin FK válidas descartadas (proyecto 2 omitido, integrante 99).
        assertEquals(
            listOf(ProyectoIntegranteEntity(1, 2, 0), ProyectoIntegranteEntity(1, 1, 1), ProyectoIntegranteEntity(3, 1, 0)),
            relaciones.captured
        )
        assertEquals("img_madera_9", novedades.captured.single().imagenKey)
        coVerify { preferencias.registrarSincronizacion(1_700_000_000_000L) }
        val estado = repo.estado.value
        assertEquals(OrigenDatos.SERVIDOR, estado.origen)
        assertFalse(estado.sinConexion)
        assertFalse(estado.refrescando)
    }

    @Test
    fun `offline con datos en Room - no toca el catalogo y marca sin conexion`() = runTest {
        coEvery { api.proyectos() } throws IOException("Failed to connect to /10.0.2.2:8081")
        coEvery { api.integrantes() } returns emptyList()
        coEvery { api.novedades() } returns emptyList()
        coEvery { api.relaciones() } returns emptyList()
        coEvery { dao.contarProyectos() } returns 26

        val resultado = repo.refrescar()

        assertEquals(TipoError.SIN_CONEXION, (resultado as Resultado.Error).error.tipo)
        coVerify(exactly = 0) { dao.reemplazarCatalogo(any(), any(), any(), any()) }
        coVerify(exactly = 0) { preferencias.registrarSincronizacion(any()) }
        assertEquals(OrigenDatos.CACHE, repo.estado.value.origen)
        assertTrue(repo.estado.value.sinConexion)
    }

    @Test
    fun `primer arranque sin backend y Room vacio - carga el seed local`() = runTest {
        coEvery { api.proyectos() } throws IOException("timeout")
        coEvery { api.integrantes() } returns emptyList()
        coEvery { api.novedades() } returns emptyList()
        coEvery { api.relaciones() } returns emptyList()
        coEvery { dao.contarProyectos() } returns 0

        repo.refrescar()

        assertEquals(26, proyectos.captured.size)
        assertEquals(12, proyectos.captured.count { it.codigoQr != null })
        assertEquals(8, integrantes.captured.size)
        assertEquals(66, relaciones.captured.size)
        assertEquals(4, novedades.captured.size)
        // El equipo del proyecto 4 conserva el orden del seed: 1, 2, 4, 7.
        assertEquals(listOf(1, 2, 4, 7), relaciones.captured.filter { it.idProyecto == 4 }.sortedBy { it.orden }.map { it.idIntegrante })
        assertEquals(OrigenDatos.SEED, repo.estado.value.origen)
        assertTrue(repo.estado.value.sinConexion)
    }

    @Test
    fun `error 500 del servidor se informa como SERVIDOR`() = runTest {
        val cuerpo = """{"status":500,"error":"Internal Server Error","mensaje":"Ocurrió un error interno","campos":{}}"""
        coEvery { api.proyectos() } throws HttpException(Response.error<Any>(500, cuerpo.toResponseBody("application/json".toMediaType())))
        coEvery { api.integrantes() } returns emptyList()
        coEvery { api.novedades() } returns emptyList()
        coEvery { api.relaciones() } returns emptyList()
        coEvery { dao.contarProyectos() } returns 3

        val error = (repo.refrescar() as Resultado.Error).error

        assertEquals(TipoError.SERVIDOR, error.tipo)
        assertEquals("Ocurrió un error interno", error.mensaje)
    }

    @Test
    fun `el refresco completo son exactamente 4 GET (sin N+1)`() = runTest {
        coEvery { api.proyectos() } returns listOf(proyectoDto(1))
        coEvery { api.integrantes() } returns listOf(integranteDto(1))
        coEvery { api.relaciones() } returns listOf(RelacionDto(1, 1, 0))
        coEvery { api.novedades() } returns emptyList()

        repo.refrescar()

        coVerify(exactly = 1) { api.proyectos(); api.integrantes(); api.relaciones(); api.novedades() }
        coVerify(exactly = 0) { api.integrantesDeProyecto(any()) }
    }

    @Test
    fun `los Flows de Room se mapean al dominio`() = runTest {
        every { dao.observarConteoPorTipo() } returns flowOf(listOf(ConteoPorTipo(TipoContenido.PROYECTO, 12)))
        every { dao.observarFiltrados(TipoContenido.PROYECTO, null, "sismica") } returns flowOf(emptyList())
        every { dao.observarPorId(7) } returns flowOf(null)

        val conteos = repo.observarConteos().first()
        repo.observarFiltrados(TipoContenido.PROYECTO, null, "  SÍSMICA ").first()

        assertEquals(mapOf(TipoContenido.PROYECTO to 12, TipoContenido.CAPACIDAD_ID to 0, TipoContenido.PUBLICACION to 0), conteos)
        verify { dao.observarFiltrados(TipoContenido.PROYECTO, null, "sismica") }
        assertNull(repo.observarProyecto(7).first())
    }
}
