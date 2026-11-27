package cl.uc.cimuce.ui.screens.contacto

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.CreationExtras
import app.cash.turbine.test
import cl.uc.cimuce.data.model.DatosSolicitud
import cl.uc.cimuce.data.model.EstadoSolicitud
import cl.uc.cimuce.data.model.PerfilUsuario
import cl.uc.cimuce.data.model.Solicitud
import cl.uc.cimuce.data.remote.Resultado
import cl.uc.cimuce.data.sync.VinculacionRepository
import cl.uc.cimuce.testutil.CatalogoFalso
import cl.uc.cimuce.testutil.MainDispatcherRule
import cl.uc.cimuce.ui.UiState
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.reflect.KClass

@OptIn(ExperimentalCoroutinesApi::class)
class ContactoViewModelTest {

    // StandardTestDispatcher: el delay de 5 s del "Deshacer" avanza solo con advanceTimeBy (tiempo virtual).
    @get:Rule
    val main = MainDispatcherRule(StandardTestDispatcher())

    private val catalogo = CatalogoFalso()
    private val solicitudes = MutableStateFlow<List<Solicitud>>(emptyList())
    private val avisos = MutableSharedFlow<String>()
    private val vinculacion = mockk<VinculacionRepository>()

    private fun solicitud(localId: Long, idProyecto: Int?) = Solicitud(
        localId = localId, remoteId = localId * 10,
        datos = DatosSolicitud("Ana", "Org", "ana@ejemplo.cl", PerfilUsuario.ACADEMIA, "Hola", idProyecto),
        estado = EstadoSolicitud.PENDIENTE, fechaCreacion = 1L, pendienteSync = false
    )

    @Before
    fun preparar() {
        every { vinculacion.solicitudes } returns solicitudes
        every { vinculacion.avisos } returns avisos
        justRun { vinculacion.sincronizarEnSegundoPlano() }
        coEvery { vinculacion.eliminarSolicitud(any()) } answers { solicitudes.value = solicitudes.value.filter { it.localId != firstArg<Long>() } }
        solicitudes.value = listOf(solicitud(1, 3), solicitud(2, null), solicitud(3, 999))
    }

    private fun TestScope.vm() = ContactoViewModel(vinculacion, catalogo, backgroundScope)

    private fun UiState<List<SolicitudItem>>.items() = (this as UiState.Exito).datos

    @Test
    fun dadasSolicitudes_cuandoObserva_entoncesCadaUnaLlevaElTituloDeSuProyectoSiExiste() = runTest {
        vm().solicitudes.test {
            assertEquals(UiState.Cargando, awaitItem())
            val items = awaitItem().items()
            assertEquals(listOf(1L, 2L, 3L), items.map { it.solicitud.localId })
            assertEquals(catalogo.proyectos.value.first { it.idProyecto == 3 }.titulo, items[0].tituloProyecto)
            assertNull("sin proyecto relacionado", items[1].tituloProyecto)
            assertNull("proyecto que ya no está en el catálogo", items[2].tituloProyecto)
        }
    }

    @Test
    fun dadaUnaEliminacion_cuandoPasanLos5Segundos_entoncesSeEliminaDeVerdad() = runTest {
        val vm = vm()
        vm.solicitudes.test {
            skipItems(2)
            vm.eliminarConDeshacer(2)
            assertEquals("se oculta al instante", listOf(1L, 3L), awaitItem().items().map { it.solicitud.localId })

            advanceTimeBy(ContactoViewModel.ESPERA_DESHACER_MS - 1)
            coVerify(exactly = 0) { vinculacion.eliminarSolicitud(any()) }

            advanceTimeBy(2)
            runCurrent()
            coVerify(exactly = 1) { vinculacion.eliminarSolicitud(2) }
            assertEquals("ya no está en Room", listOf(1L, 3L), solicitudes.value.map { it.localId })
            // Al quitarla de "ocultas" y de Room a la vez la lista no cambia: no hay parpadeo de la tarjeta.
            expectNoEvents()
            assertEquals(listOf(1L, 3L), vm.solicitudes.value.items().map { it.solicitud.localId })
        }
    }

    @Test
    fun dadaUnaEliminacion_cuandoDeshaceAntesDe5Segundos_entoncesNoSeEliminaYReaparece() = runTest {
        val vm = vm()
        vm.solicitudes.test {
            skipItems(2)
            vm.eliminarConDeshacer(1)
            awaitItem()
            advanceTimeBy(3_000)
            vm.deshacer(1)
            assertEquals(listOf(1L, 2L, 3L), awaitItem().items().map { it.solicitud.localId })

            advanceTimeBy(10_000)
            runCurrent()
            coVerify(exactly = 0) { vinculacion.eliminarSolicitud(any()) }
        }
    }

    @Test
    fun dadaUnaEliminacionEnEspera_cuandoSeDestruyeElViewModel_entoncesSeEjecutaIgualEnElScopeDeLaApp() = runTest {
        val store = ViewModelStore()
        val vm = ViewModelProvider.create(store, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: KClass<T>, extras: CreationExtras): T =
                ContactoViewModel(vinculacion, catalogo, backgroundScope) as T
        })[ContactoViewModel::class]

        vm.eliminarConDeshacer(3)
        runCurrent()
        store.clear() // onCleared: el usuario ya confirmó la eliminación
        runCurrent()

        coVerify(exactly = 1) { vinculacion.eliminarSolicitud(3) }
    }

    @Test
    fun cuandoEntraAContacto_entoncesSincronizaEnSegundoPlano() = runTest {
        vm().alEntrar()
        verify { vinculacion.sincronizarEnSegundoPlano() }
    }

    @Test
    fun dadoUnPullToRefresh_cuandoTerminaLaSincronizacion_entoncesApagaElIndicador() = runTest {
        val fin = CompletableDeferred<Resultado<Unit>>()
        coEvery { vinculacion.sincronizar() } coAnswers { fin.await() }
        val vm = vm()

        vm.refrescar()
        runCurrent()
        assertTrue(vm.refrescando.value)

        fin.complete(Resultado.Exito(Unit))
        runCurrent()
        assertFalse(vm.refrescando.value)
    }

    @Test
    fun dadoUnAvisoDelMotorDeSync_cuandoSeEmite_entoncesLlegaALaPantalla() = runTest {
        val vm = vm()
        vm.avisos.test {
            avisos.emit("La solicitud ya fue respondida")
            assertEquals("La solicitud ya fue respondida", awaitItem())
        }
    }
}
