package cl.uc.cimuce.ui.screens.detalle

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import cl.uc.cimuce.data.repository.EstadoCatalogo
import cl.uc.cimuce.testutil.CatalogoFalso
import cl.uc.cimuce.testutil.MainDispatcherRule
import cl.uc.cimuce.ui.UiState
import cl.uc.cimuce.ui.navigation.Rutas
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DetalleViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val catalogo = CatalogoFalso()

    private fun vm(id: Int?) = DetalleViewModel(
        SavedStateHandle(if (id == null) emptyMap() else mapOf(Rutas.ARG_ID_PROYECTO to id)),
        catalogo
    )

    @Test
    fun dadoUnIdExistente_cuandoObserva_entoncesExitoConElProyecto() = runTest {
        vm(3).proyecto.test {
            assertEquals(3, (awaitItem() as UiState.Exito).datos.idProyecto)
        }
    }

    @Test
    fun dadoUnProyectoConEquipo_cuandoObserva_entoncesIntegrantesEnOrdenEIniciativasDeCadaUno() = runTest {
        val vm = vm(1)
        val equipo = catalogo.relaciones.value.filter { it.idProyecto == 1 }.map { it.idIntegrante }
        assertTrue("el seed debe tener equipo en el proyecto 1", equipo.isNotEmpty())

        vm.integrantes.test { assertEquals(equipo, awaitItem().map { it.idIntegrante }) }

        vm.iniciativas.test {
            val mapa = expectMostRecentItem()
            assertEquals(equipo.toSet(), mapa.keys)
            val primero = equipo.first()
            val suyos = catalogo.relaciones.value.filter { it.idIntegrante == primero }.map { it.idProyecto }
            assertEquals(suyos, mapa.getValue(primero).map { it.idProyecto })
            assertEquals(mapa.getValue(primero), vm.iniciativasDe(primero))
        }
    }

    @Test
    fun dadoUnProyectoSinEquipo_cuandoObserva_entoncesNoHayIniciativas() = runTest {
        catalogo.relaciones.value = emptyList()
        val vm = vm(1)
        vm.iniciativas.test { assertEquals(emptyMap<Int, Any>(), awaitItem()) }
        assertTrue(vm.iniciativasDe(99).isEmpty())
    }

    @Test
    fun dadoUnIdInexistente_cuandoYaTerminoLaCarga_entoncesErrorAmigable() = runTest {
        vm(999).proyecto.test { assertEquals(UiState.Error("No encontramos este contenido"), awaitItem()) }
    }

    @Test
    fun dadoSinArgumentoDeNavegacion_cuandoObserva_entoncesError() = runTest {
        vm(null).proyecto.test { assertTrue(awaitItem() is UiState.Error) }
    }

    @Test
    fun dadoQueElCatalogoAunCarga_cuandoElProyectoLlegaARoom_entoncesCargandoYLuegoExito() = runTest {
        val todos = catalogo.proyectos.value
        catalogo.vaciar()
        catalogo.estado.value = EstadoCatalogo(refrescando = true)
        vm(5).proyecto.test {
            assertEquals(UiState.Cargando, awaitItem())
            catalogo.proyectos.value = todos
            assertEquals(5, (awaitItem() as UiState.Exito).datos.idProyecto)
        }
    }
}
