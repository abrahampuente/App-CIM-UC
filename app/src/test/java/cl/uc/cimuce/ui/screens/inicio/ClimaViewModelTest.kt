package cl.uc.cimuce.ui.screens.inicio

import cl.uc.cimuce.data.clima.ClimaRepository
import cl.uc.cimuce.data.remote.ApiError
import cl.uc.cimuce.data.remote.Resultado
import cl.uc.cimuce.data.remote.TipoError
import cl.uc.cimuce.domain.clima.Ciudad
import cl.uc.cimuce.domain.clima.ClasificacionCHE
import cl.uc.cimuce.domain.clima.ClimaMadera
import cl.uc.cimuce.domain.clima.CondicionClima
import cl.uc.cimuce.domain.clima.IconoClima
import cl.uc.cimuce.ui.UiState
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ClimaViewModelTest {

    private val ciudad = MutableStateFlow(Ciudad.SANTIAGO)
    private val repo = mockk<ClimaRepository>()

    private fun clima(c: Ciudad, temp: Double = 18.8) = ClimaMadera(
        ciudad = c, temperatura = temp, humedad = 71.0, che = 13.4, clasificacion = ClasificacionCHE.MODERADO,
        condicion = CondicionClima("Despejado", IconoClima.DESPEJADO), serieHoraria = emptyList(), actualizadoEn = 1L
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { repo.ciudad } returns ciudad
        coEvery { repo.cambiarCiudad(any()) } answers { ciudad.value = firstArg() }
    }

    @After
    fun limpiar() = Dispatchers.resetMain()

    @Test
    fun `parte en Cargando y pasa a Exito con la ciudad persistida`() = runTest {
        val respuesta = CompletableDeferred<Resultado<ClimaMadera>>()
        coEvery { repo.obtener(Ciudad.SANTIAGO) } coAnswers { respuesta.await() }

        val vm = ClimaViewModel(repo)
        assertEquals(UiState.Cargando, vm.estado.value.contenido)

        respuesta.complete(Resultado.Exito(clima(Ciudad.SANTIAGO)))
        assertEquals(18.8, (vm.estado.value.contenido as UiState.Exito).datos.temperatura, 1e-9)
        assertEquals(Ciudad.SANTIAGO, vm.estado.value.ciudad)
    }

    @Test
    fun `error del repositorio se muestra como Error con su mensaje`() = runTest {
        coEvery { repo.obtener(any()) } returns Resultado.Error(ApiError(TipoError.SIN_CONEXION, "Sin conexión: aún no hay datos del clima guardados"))

        val vm = ClimaViewModel(repo)

        assertEquals(UiState.Error("Sin conexión: aún no hay datos del clima guardados"), vm.estado.value.contenido)
    }

    @Test
    fun `cambiar de ciudad la persiste y carga sus datos`() = runTest {
        coEvery { repo.obtener(Ciudad.SANTIAGO) } returns Resultado.Exito(clima(Ciudad.SANTIAGO))
        coEvery { repo.obtener(Ciudad.VALDIVIA) } returns Resultado.Exito(clima(Ciudad.VALDIVIA, temp = 9.5))
        val vm = ClimaViewModel(repo)

        vm.seleccionarCiudad(Ciudad.VALDIVIA)

        coVerify { repo.cambiarCiudad(Ciudad.VALDIVIA) }
        assertEquals(Ciudad.VALDIVIA, vm.estado.value.ciudad)
        assertEquals(9.5, (vm.estado.value.contenido as UiState.Exito).datos.temperatura, 1e-9)
        vm.seleccionarCiudad(Ciudad.VALDIVIA) // misma ciudad: no recarga
        coVerify(exactly = 1) { repo.obtener(Ciudad.VALDIVIA) }
    }

    @Test
    fun `refrescar con datos no vuelve a Cargando y alAbrir no duplica la primera carga`() = runTest {
        val pendiente = CompletableDeferred<Resultado<ClimaMadera>>()
        coEvery { repo.obtener(Ciudad.SANTIAGO) } coAnswers { pendiente.await() }
        val vm = ClimaViewModel(repo)
        vm.alAbrir() // aún cargando: no lanza otra petición
        coVerify(exactly = 1) { repo.obtener(Ciudad.SANTIAGO) }
        pendiente.complete(Resultado.Exito(clima(Ciudad.SANTIAGO)))

        val segunda = CompletableDeferred<Resultado<ClimaMadera>>()
        coEvery { repo.obtener(Ciudad.SANTIAGO) } coAnswers { segunda.await() }
        vm.refrescar()
        assertTrue("mantiene los datos mientras recarga", vm.estado.value.contenido is UiState.Exito)
        segunda.complete(Resultado.Exito(clima(Ciudad.SANTIAGO, temp = 20.0)))
        assertEquals(20.0, (vm.estado.value.contenido as UiState.Exito).datos.temperatura, 1e-9)
    }
}
