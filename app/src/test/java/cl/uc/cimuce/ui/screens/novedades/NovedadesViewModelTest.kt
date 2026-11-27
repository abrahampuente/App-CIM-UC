package cl.uc.cimuce.ui.screens.novedades

import app.cash.turbine.test
import cl.uc.cimuce.data.repository.EstadoCatalogo
import cl.uc.cimuce.data.repository.OrigenDatos
import cl.uc.cimuce.testutil.CatalogoFalso
import cl.uc.cimuce.testutil.MainDispatcherRule
import cl.uc.cimuce.ui.UiState
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class NovedadesViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val catalogo = CatalogoFalso()

    @Test
    fun dadasLasNovedadesEnRoom_cuandoObserva_entoncesExitoConLas4() = runTest {
        NovedadesViewModel(catalogo).novedades.test { assertEquals(4, (awaitItem() as UiState.Exito).datos.size) }
    }

    @Test
    fun dadoRoomVacio_cuandoCargaYLuegoFalla_entoncesCargandoYErrores() = runTest {
        catalogo.vaciar()
        catalogo.estado.value = EstadoCatalogo(refrescando = true)
        NovedadesViewModel(catalogo).novedades.test {
            assertEquals(UiState.Cargando, awaitItem())
            catalogo.sinConexion()
            assertEquals(UiState.Error("Sin conexión con el servidor"), awaitItem())
            catalogo.estado.value = EstadoCatalogo(origen = OrigenDatos.SERVIDOR)
            assertEquals(UiState.Error("No hay novedades disponibles"), awaitItem())
        }
    }

    @Test
    fun dadaUnaNovedad_cuandoSeAlternaDosVeces_entoncesSeExpandeYSeContrae() {
        val vm = NovedadesViewModel(catalogo)
        vm.alternar(2)
        vm.alternar(3)
        assertEquals(setOf(2, 3), vm.expandidas.value)
        vm.alternar(2)
        assertEquals(setOf(3), vm.expandidas.value)
    }

    @Test
    fun cuandoRefresca_entoncesPideUnRefrescoAlRepositorio() {
        NovedadesViewModel(catalogo).refrescar()
        assertEquals(1, catalogo.refrescos)
    }
}
