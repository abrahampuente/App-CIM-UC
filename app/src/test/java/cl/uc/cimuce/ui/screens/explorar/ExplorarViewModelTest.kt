package cl.uc.cimuce.ui.screens.explorar

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import cl.uc.cimuce.data.model.AreaTematica
import cl.uc.cimuce.data.model.TipoContenido
import cl.uc.cimuce.data.remote.Resultado
import cl.uc.cimuce.data.repository.EstadoCatalogo
import cl.uc.cimuce.data.repository.OrigenDatos
import cl.uc.cimuce.testutil.CatalogoFalso
import cl.uc.cimuce.testutil.MainDispatcherRule
import cl.uc.cimuce.ui.UiState
import cl.uc.cimuce.ui.navigation.Rutas
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ExplorarViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val catalogo = CatalogoFalso()

    private fun vm(handle: SavedStateHandle = SavedStateHandle()) = ExplorarViewModel(handle, catalogo)

    private fun UiState<*>.lista() = (this as UiState.Exito<*>).datos as List<*>

    @Test
    fun dadosArgumentosDeNavegacion_cuandoSeCrea_entoncesAplicaTipoYTexto() = runTest {
        val vm = vm(SavedStateHandle(mapOf(Rutas.ARG_TIPO to "PUBLICACION", Rutas.ARG_Q to "madera")))

        assertEquals(TipoContenido.PUBLICACION, vm.tipo.value)
        assertEquals("madera", vm.texto.value)
        vm.resultados.test {
            awaitItem()
            assertEquals(Triple(TipoContenido.PUBLICACION, null, "madera"), catalogo.filtrosPedidos.last())
        }
    }

    @Test
    fun dadoUnTipoDesconocidoEnLaRuta_cuandoSeCrea_entoncesNoFiltraPorTipo() {
        val vm = vm(SavedStateHandle(mapOf(Rutas.ARG_TIPO to "NO_EXISTE")))
        assertNull(vm.tipo.value)
        assertEquals("", vm.texto.value)
        assertNull(vm.area.value)
    }

    @Test
    fun dadoElCatalogo_cuandoEligeTipo_entoncesFiltraYLoGuardaEnElSavedStateHandle() = runTest {
        val handle = SavedStateHandle()
        val vm = vm(handle)
        vm.resultados.test {
            assertEquals(26, awaitItem().lista().size)

            vm.elegirTipo(TipoContenido.PROYECTO)
            assertEquals(12, awaitItem().lista().size)
            assertEquals("PROYECTO", handle.get<String>(Rutas.ARG_TIPO))

            vm.elegirTipo(null)
            assertEquals(26, awaitItem().lista().size)
            assertNull(handle.get<String>(Rutas.ARG_TIPO))
        }
    }

    @Test
    fun dadaUnAreaActiva_cuandoSeTocaOtraVez_entoncesSeDesactiva() {
        val handle = SavedStateHandle()
        val vm = vm(handle)

        vm.alternarArea(AreaTematica.SUSTENTABILIDAD)
        assertEquals(AreaTematica.SUSTENTABILIDAD, vm.area.value)
        assertEquals(AreaTematica.SUSTENTABILIDAD, handle.get<String>("area"))

        vm.alternarArea(AreaTematica.NORMALIZACION)
        assertEquals("elegir otra área reemplaza la anterior", AreaTematica.NORMALIZACION, vm.area.value)

        vm.alternarArea(AreaTematica.NORMALIZACION)
        assertNull(vm.area.value)
        assertNull(handle.get<String>("area"))
    }

    @Test
    fun dadosVariosFiltrosSinCoincidencias_cuandoLimpia_entoncesVuelveAlCatalogoCompleto() = runTest {
        val handle = SavedStateHandle()
        val vm = vm(handle)
        vm.elegirTipo(TipoContenido.CAPACIDAD_ID)
        vm.alternarArea(AreaTematica.SUSTENTABILIDAD)
        vm.cambiarTexto("zzz-sin-coincidencias")

        vm.resultados.test {
            assertEquals("sin coincidencias es Éxito con lista vacía, no Error", emptyList<Any>(), awaitItem().lista())
            vm.limpiarFiltros()
            assertEquals(26, expectMostRecentItem().lista().size)
        }
        assertNull(vm.tipo.value)
        assertNull(vm.area.value)
        assertEquals("", vm.texto.value)
        assertEquals("", handle.get<String>(Rutas.ARG_Q))
        assertNull(handle.get<String>("area"))
    }

    @Test
    fun dadoRoomVacioYPrimeraCargaEnCurso_cuandoObserva_entoncesEstaCargando() = runTest {
        catalogo.vaciar()
        catalogo.estado.value = EstadoCatalogo(refrescando = true)
        vm().resultados.test { assertEquals(UiState.Cargando, awaitItem()) }
    }

    @Test
    fun dadoRoomVacioYErrorDeRed_cuandoObserva_entoncesErrorConElMensajeDelRepositorio() = runTest {
        catalogo.vaciar()
        catalogo.sinConexion()
        vm().resultados.test { assertEquals(UiState.Error("Sin conexión con el servidor"), awaitItem()) }
    }

    @Test
    fun dadoRoomVacioSinError_cuandoObserva_entoncesErrorGenerico() = runTest {
        catalogo.vaciar()
        catalogo.estado.value = EstadoCatalogo(origen = OrigenDatos.SERVIDOR)
        vm().resultados.test { assertEquals(UiState.Error("No hay contenido disponible"), awaitItem()) }
    }

    @Test
    fun dadoUnErrorDeRedConDatosEnCache_cuandoObserva_entoncesSigueMostrandoLosDatos() = runTest {
        catalogo.sinConexion()
        val vm = vm()
        vm.resultados.test { assertEquals(26, awaitItem().lista().size) }
        assertTrue("el banner se basa en este estado", vm.estadoCatalogo.value.sinConexion)
    }

    @Test
    fun dadoUnPullToRefresh_cuandoRefresca_entoncesElIndicadorSoloDuraLoQueDuraElRefresco() = runTest {
        val bloqueo = CompletableDeferred<Resultado<Unit>>()
        catalogo.bloqueoRefresco = bloqueo
        val vm = vm()

        vm.refrescar()
        assertTrue(vm.refrescandoManual.value)
        assertEquals(1, catalogo.refrescos)

        bloqueo.complete(Resultado.Exito(Unit))
        assertFalse(vm.refrescandoManual.value)
    }
}
