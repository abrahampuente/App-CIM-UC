package cl.uc.cimuce.ui.screens.inicio

import app.cash.turbine.test
import cl.uc.cimuce.data.model.PerfilUsuario
import cl.uc.cimuce.data.model.TipoContenido
import cl.uc.cimuce.data.remote.Resultado
import cl.uc.cimuce.data.repository.EstadoCatalogo
import cl.uc.cimuce.data.repository.OrigenDatos
import cl.uc.cimuce.testutil.CatalogoFalso
import cl.uc.cimuce.testutil.MainDispatcherRule
import cl.uc.cimuce.ui.UiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class InicioViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val catalogo = CatalogoFalso()

    private fun UiState<InicioUiState>.datos() = (this as UiState.Exito).datos

    @Test
    fun dadoElCatalogo_cuandoAunNoHayPerfil_entoncesExitoConConteosNovedadYRecientesSinRecomendados() = runTest {
        InicioViewModel(catalogo).uiState.test {
            val d = awaitItem().datos()
            assertNull(d.perfil)
            assertTrue(d.recomendados.isEmpty())
            val esperado = TipoContenido.entries.associateWith { t -> catalogo.proyectos.value.count { it.tipoContenido == t } }
            assertEquals(esperado, d.conteos)
            assertEquals(26, d.conteos.values.sum())
            assertEquals(catalogo.novedades.value.first(), d.novedadDestacada)
            assertEquals(3, d.recientes.size)
            assertTrue(d.recientes.all { it.tipoContenido == TipoContenido.PROYECTO })
        }
    }

    @Test
    fun dadoUnPerfil_cuandoCambia_entoncesRecalculaLosRecomendadosDeEsePerfil() = runTest {
        val vm = InicioViewModel(catalogo)
        vm.uiState.test {
            awaitItem()
            vm.actualizarPerfil(PerfilUsuario.ACADEMIA)
            val d = awaitItem().datos()
            assertEquals(PerfilUsuario.ACADEMIA, d.perfil)
            assertTrue(d.recomendados.isNotEmpty())
            assertTrue(d.recomendados.all { PerfilUsuario.ACADEMIA in it.perfilesAfines })

            vm.actualizarPerfil(PerfilUsuario.SECTOR_PUBLICO)
            val publico = awaitItem().datos()
            assertTrue(publico.recomendados.all { PerfilUsuario.SECTOR_PUBLICO in it.perfilesAfines })
        }
    }

    @Test
    fun dadoRoomVacio_cuandoCargaYLuegoFalla_entoncesCargandoYErrorAmigable() = runTest {
        catalogo.vaciar()
        catalogo.estado.value = EstadoCatalogo(refrescando = true)
        InicioViewModel(catalogo).uiState.test {
            assertEquals(UiState.Cargando, awaitItem())
            catalogo.sinConexion()
            assertEquals(UiState.Error("Sin conexión con el servidor"), awaitItem())
        }
    }

    @Test
    fun dadoRoomVacioSinError_cuandoObserva_entoncesErrorGenerico() = runTest {
        catalogo.vaciar()
        catalogo.estado.value = EstadoCatalogo(origen = OrigenDatos.SEED)
        InicioViewModel(catalogo).uiState.test { assertEquals(UiState.Error("No hay contenido disponible"), awaitItem()) }
    }

    @Test
    fun dadoUnPullToRefresh_cuandoTermina_entoncesApagaElIndicador() = runTest {
        val bloqueo = CompletableDeferred<Resultado<Unit>>()
        catalogo.bloqueoRefresco = bloqueo
        val vm = InicioViewModel(catalogo)

        vm.refrescar()
        assertTrue(vm.refrescandoManual.value)

        bloqueo.complete(Resultado.Exito(Unit))
        assertFalse(vm.refrescandoManual.value)
        assertEquals(1, catalogo.refrescos)
        assertEquals(catalogo.estado.value, vm.estadoCatalogo.value)
    }
}
