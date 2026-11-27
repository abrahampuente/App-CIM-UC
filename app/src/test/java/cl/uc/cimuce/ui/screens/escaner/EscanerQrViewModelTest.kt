package cl.uc.cimuce.ui.screens.escaner

import cl.uc.cimuce.data.remote.ApiError
import cl.uc.cimuce.data.remote.Resultado
import cl.uc.cimuce.data.remote.TipoError
import cl.uc.cimuce.data.repository.CatalogoRepository
import cl.uc.cimuce.data.repository.FeriaRepository
import cl.uc.cimuce.data.seed.SeedLocal
import cl.uc.cimuce.data.sync.VinculacionRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EscanerQrViewModelTest {

    private val despachador = StandardTestDispatcher()
    private val catalogo = mockk<CatalogoRepository>()
    private val feria = mockk<FeriaRepository>()
    private val vinculacion = mockk<VinculacionRepository>()
    private var ahora = 10_000L
    private lateinit var vm: EscanerQrViewModel

    private val p4 = SeedLocal.getPorId(4)!! // CIMUC-P-004

    @Before
    fun preparar() {
        Dispatchers.setMain(despachador)
        justRun { vinculacion.sincronizarEnSegundoPlano() }
        coEvery { catalogo.buscarPorCodigoQr("CIMUC-P-004") } returns Resultado.Exito(p4)
        coEvery { feria.registrarEscaneo(p4) } returns true
        vm = EscanerQrViewModel(catalogo, feria, vinculacion, reloj = { ahora })
    }

    @After
    fun limpiar() = Dispatchers.resetMain()

    @Test
    fun `sin permiso parte en SinPermiso y al concederlo pasa a Escaneando`() {
        vm.iniciar(permisoConcedido = false)
        assertEquals(EstadoEscaner.SinPermiso, vm.estado.value)
        assertFalse(vm.aceptaCodigos)
        assertFalse(vm.codigoDetectado("CIMUC-P-004")) // la cámara no está activa

        vm.permisoCambiado(true)
        assertEquals(EstadoEscaner.Escaneando, vm.estado.value)
        vm.permisoCambiado(false)
        assertEquals(EstadoEscaner.SinPermiso, vm.estado.value)
    }

    @Test
    fun `QR valido - Resolviendo, registra el escaneo, sincroniza y termina en Exito`() = runTest(despachador) {
        vm.iniciar(true)

        assertTrue(vm.codigoDetectado("cimuc://proyecto/CIMUC-P-004"))
        assertEquals(EstadoEscaner.Resolviendo("CIMUC-P-004"), vm.estado.value)
        assertFalse("el análisis se pausa mientras se resuelve", vm.aceptaCodigos)
        advanceUntilIdle()

        assertEquals(EstadoEscaner.Exito(p4), vm.estado.value)
        coVerify { feria.registrarEscaneo(p4) }
        verify { vinculacion.sincronizarEnSegundoPlano() }
    }

    @Test
    fun `si ya estaba en favoritos termina en YaGuardado`() = runTest(despachador) {
        coEvery { feria.registrarEscaneo(p4) } returns false
        vm.iniciar(true)
        vm.codigoDetectado("CIMUC-P-004")
        advanceUntilIdle()
        assertEquals(EstadoEscaner.YaGuardado(p4), vm.estado.value)
    }

    @Test
    fun `mientras se resuelve se ignoran otros codigos`() = runTest(despachador) {
        val pendiente = CompletableDeferred<Resultado<cl.uc.cimuce.data.model.Proyecto>>()
        coEvery { catalogo.buscarPorCodigoQr("CIMUC-P-004") } coAnswers { pendiente.await() }
        vm.iniciar(true)
        vm.codigoDetectado("CIMUC-P-004")
        runCurrent()

        assertFalse(vm.codigoDetectado("CIMUC-P-001"))
        assertEquals("Espera: ya se está buscando un código", vm.ingresarManual("CIMUC-P-001"))
        pendiente.complete(Resultado.Exito(p4))
        advanceUntilIdle()
        coVerify(exactly = 0) { catalogo.buscarPorCodigoQr("CIMUC-P-001") }
    }

    @Test
    fun `codigo no reconocido - aviso de 2 s y el escaneo sigue`() = runTest(despachador) {
        vm.iniciar(true)

        assertTrue(vm.codigoDetectado("https://otro-sitio.cl"))
        assertEquals(EstadoEscaner.Error("Código no reconocido"), vm.estado.value)
        assertTrue("la cámara sigue leyendo durante el aviso", vm.aceptaCodigos)

        advanceTimeBy(EscanerQrViewModel.ESPERA_AVISO_MS + 1)
        assertEquals(EstadoEscaner.Escaneando, vm.estado.value)
        coVerify(exactly = 0) { catalogo.buscarPorCodigoQr(any()) }
    }

    @Test
    fun `proyecto inexistente y sin conexion muestran avisos distintos`() = runTest(despachador) {
        coEvery { catalogo.buscarPorCodigoQr("CIMUC-P-099") } returns Resultado.Error(ApiError(TipoError.NO_ENCONTRADO, "x", status = 404))
        coEvery { catalogo.buscarPorCodigoQr("CIMUC-P-011") } returns Resultado.Error(ApiError(TipoError.SIN_CONEXION, "x"))
        vm.iniciar(true)

        vm.codigoDetectado("CIMUC-P-099")
        advanceUntilIdle()
        assertEquals(EstadoEscaner.Escaneando, vm.estado.value) // el aviso ya expiró
        vm.codigoDetectado("CIMUC-P-099".lowercase()) // otro contenido: no lo frena el debounce
        runCurrent()
        assertEquals(EstadoEscaner.Error("No hay ningún proyecto con el código CIMUC-P-099"), vm.estado.value)

        vm.codigoDetectado("CIMUC-P-011")
        runCurrent()
        assertEquals(EstadoEscaner.Error("Sin conexión: no se pudo verificar CIMUC-P-011"), vm.estado.value)
    }

    @Test
    fun `debounce - el mismo contenido seguido no se procesa dos veces`() = runTest(despachador) {
        vm.iniciar(true)
        assertTrue(vm.codigoDetectado("hola"))
        ahora += 500
        assertFalse("mismo código dentro de la ventana", vm.codigoDetectado("hola"))
        ahora += EscanerQrViewModel.DEBOUNCE_MS
        assertTrue("pasada la ventana se vuelve a avisar", vm.codigoDetectado("hola"))
    }

    @Test
    fun `seguir escaneando vuelve a Escaneando y no relee al tiro el mismo QR`() = runTest(despachador) {
        vm.iniciar(true)
        vm.codigoDetectado("CIMUC-P-004")
        advanceUntilIdle()
        assertEquals(EstadoEscaner.Exito(p4), vm.estado.value)

        ahora += 10_000
        vm.seguirEscaneando()
        assertEquals(EstadoEscaner.Escaneando, vm.estado.value)
        assertFalse("el QR sigue frente a la cámara", vm.codigoDetectado("CIMUC-P-004"))
        ahora += EscanerQrViewModel.DEBOUNCE_MS
        assertTrue(vm.codigoDetectado("CIMUC-P-004"))
    }

    @Test
    fun `ingreso manual valida el formato y funciona sin permiso de camara`() = runTest(despachador) {
        vm.iniciar(false)

        assertEquals("Código no reconocido: usa el formato CIMUC-P-000", vm.ingresarManual("CIMUC-4"))
        assertEquals(EstadoEscaner.SinPermiso, vm.estado.value)

        assertNull(vm.ingresarManual(" cimuc-p-004 "))
        advanceUntilIdle()
        assertEquals(EstadoEscaner.Exito(p4), vm.estado.value)
        vm.seguirEscaneando()
        assertEquals("sin permiso vuelve a SinPermiso", EstadoEscaner.SinPermiso, vm.estado.value)
    }

    @Test
    fun `offline - el proyecto esta en Room, el escaneo queda pendiente y igual es Exito`() = runTest(despachador) {
        // buscarPorCodigoQr resuelve desde Room; registrarEscaneo solo escribe en Room (PENDIENTE_CREAR).
        vm.iniciar(true)
        vm.ingresarManual("CIMUC-P-004")
        advanceUntilIdle()
        assertEquals(EstadoEscaner.Exito(p4), vm.estado.value)
        verify { vinculacion.sincronizarEnSegundoPlano() } // sin red, el motor lo deja pendiente y programa WorkManager
    }

    @Test
    fun `iniciar de nuevo limpia el estado anterior`() = runTest(despachador) {
        vm.iniciar(true)
        vm.codigoDetectado("basura")
        vm.iniciar(true)
        assertEquals(EstadoEscaner.Escaneando, vm.estado.value)
        assertTrue(vm.codigoDetectado("basura")) // el debounce también se reinicia
    }
}
