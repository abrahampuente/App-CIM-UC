package cl.uc.cimuce.data.repository

import cl.uc.cimuce.data.local.dao.CatalogoDao
import cl.uc.cimuce.data.local.entity.ProyectoEntity
import cl.uc.cimuce.data.mapper.aEntity
import cl.uc.cimuce.data.prefs.PreferenciasRepository
import cl.uc.cimuce.data.remote.CatalogoApi
import cl.uc.cimuce.data.remote.ClienteRed
import cl.uc.cimuce.data.remote.Resultado
import cl.uc.cimuce.data.remote.TipoError
import cl.uc.cimuce.data.remote.dto.ProyectoDto
import cl.uc.cimuce.data.seed.SeedLocal
import io.mockk.coEvery
import io.mockk.coJustRun
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/** Resolución de un QR del Modo Feria: Room primero, API después (y se guarda en Room). */
@OptIn(ExperimentalCoroutinesApi::class)
class BuscarPorCodigoQrTest {

    private val api = mockk<CatalogoApi>()
    private val dao = mockk<CatalogoDao>()
    private val repo = CatalogoRepositoryImpl(
        api, dao, mockk<PreferenciasRepository>(), SeedLocal, ClienteRed.json, UnconfinedTestDispatcher()
    )

    private val dto = ProyectoDto(
        idProyecto = 27, titulo = "Pasarela Peatonal Prefabricada", descripcionBreve = "Breve",
        descripcionDetallada = "Detalle", tipoContenido = "PROYECTO", areaTematica = "Construcción Industrializada",
        anoEjecucion = 2026, estadoProyecto = "En curso", imagenKey = "img_madera_5", codigoQr = "CIMUC-P-027",
        perfilesAfines = listOf("EMPRESA")
    )

    @Test
    fun `si esta en Room no consulta la API`() = runTest {
        coEvery { dao.obtenerPorCodigoQr("CIMUC-P-004") } returns SeedLocal.getPorId(4)!!.aEntity()

        val p = (repo.buscarPorCodigoQr("CIMUC-P-004") as Resultado.Exito).datos

        assertEquals(4, p.idProyecto)
        coVerify(exactly = 0) { api.proyectoPorQr(any()) }
    }

    @Test
    fun `si no esta en Room lo trae de la API y lo guarda`() = runTest {
        coEvery { dao.obtenerPorCodigoQr("CIMUC-P-027") } returns null
        coEvery { api.proyectoPorQr("CIMUC-P-027") } returns dto
        val guardado = slot<ProyectoEntity>()
        coJustRun { dao.guardarProyecto(capture(guardado)) }

        val p = (repo.buscarPorCodigoQr("CIMUC-P-027") as Resultado.Exito).datos

        assertEquals(27, p.idProyecto)
        assertEquals("CIMUC-P-027", guardado.captured.codigoQr)
        assertEquals("Pasarela Peatonal Prefabricada", guardado.captured.titulo)
    }

    @Test
    fun `404 de la API es NO_ENCONTRADO y no guarda nada`() = runTest {
        coEvery { dao.obtenerPorCodigoQr("CIMUC-P-099") } returns null
        coEvery { api.proyectoPorQr("CIMUC-P-099") } throws HttpException(
            Response.error<Any>(404, """{"mensaje":"No existe un proyecto asociado al código QR"}""".toResponseBody("application/json".toMediaType()))
        )

        val error = (repo.buscarPorCodigoQr("CIMUC-P-099") as Resultado.Error).error

        assertEquals(TipoError.NO_ENCONTRADO, error.tipo)
        coVerify(exactly = 0) { dao.guardarProyecto(any()) }
    }

    @Test
    fun `sin conexion y sin el proyecto en Room es SIN_CONEXION`() = runTest {
        coEvery { dao.obtenerPorCodigoQr("CIMUC-P-027") } returns null
        coEvery { api.proyectoPorQr(any()) } throws IOException()
        assertEquals(TipoError.SIN_CONEXION, (repo.buscarPorCodigoQr("CIMUC-P-027") as Resultado.Error).error.tipo)
    }

    @Test
    fun `un tipo desconocido desde la API se informa como NO_ENCONTRADO`() = runTest {
        coEvery { dao.obtenerPorCodigoQr("CIMUC-P-027") } returns null
        coEvery { api.proyectoPorQr("CIMUC-P-027") } returns dto.copy(tipoContenido = "OTRO")
        assertEquals(TipoError.NO_ENCONTRADO, (repo.buscarPorCodigoQr("CIMUC-P-027") as Resultado.Error).error.tipo)
    }
}
