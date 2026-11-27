package cl.uc.cimuce.ui

import app.cash.turbine.test
import cl.uc.cimuce.data.model.PerfilUsuario
import cl.uc.cimuce.data.prefs.PreferenciasRepository
import cl.uc.cimuce.data.remote.Resultado
import cl.uc.cimuce.data.repository.FavoritoRepository
import cl.uc.cimuce.data.sync.VinculacionRepository
import cl.uc.cimuce.testutil.CatalogoFalso
import cl.uc.cimuce.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class AppViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val catalogo = CatalogoFalso()
    private val perfil = MutableStateFlow<PerfilUsuario?>(null)
    private val idsFavoritos = MutableStateFlow<List<Int>>(emptyList())
    private val preferencias = mockk<PreferenciasRepository>()
    private val favoritos = mockk<FavoritoRepository>()
    private val vinculacion = mockk<VinculacionRepository>()

    @Before
    fun preparar() {
        every { preferencias.perfil } returns perfil
        coEvery { preferencias.guardarPerfil(any()) } answers { perfil.value = firstArg() }
        every { favoritos.favoritos } returns idsFavoritos
        coEvery { favoritos.alternar(any()) } answers {
            val id = firstArg<Int>()
            idsFavoritos.value = if (id in idsFavoritos.value) idsFavoritos.value - id else listOf(id) + idsFavoritos.value
        }
        justRun { vinculacion.sincronizarEnSegundoPlano() }
        coEvery { vinculacion.sincronizar() } returns Resultado.Exito(Unit)
    }

    private fun vm() = AppViewModel(catalogo, favoritos, preferencias, vinculacion)

    @Test
    fun cuandoSeAbreLaApp_entoncesRefrescaElCatalogoYSincronizaPendientes() {
        vm()
        assertEquals(1, catalogo.refrescos)
        verify(exactly = 1) { vinculacion.sincronizarEnSegundoPlano() }
    }

    @Test
    fun dadoSinPerfil_cuandoEligeUno_entoncesLaSesionPasaAConPerfilYSeGuarda() = runTest {
        val vm = vm()
        assertEquals(EstadoSesion.SinPerfil, vm.sesion.value)

        vm.elegirPerfil(PerfilUsuario.SECTOR_PUBLICO)

        assertEquals(EstadoSesion.ConPerfil(PerfilUsuario.SECTOR_PUBLICO), vm.sesion.value)
        assertEquals(PerfilUsuario.SECTOR_PUBLICO, vm.perfil.value)
        coVerify { preferencias.guardarPerfil(PerfilUsuario.SECTOR_PUBLICO) }
    }

    @Test
    fun dadosFavoritos_cuandoObservaGuardados_entoncesRespetaElOrdenYOmiteIdsQueNoEstanEnElCatalogo() = runTest {
        idsFavoritos.value = listOf(7, 999, 2)
        val vm = vm()
        vm.guardados.test {
            assertEquals(listOf(7, 2), expectMostRecentItem().map { it.idProyecto })
        }
        assertEquals(setOf(7, 999, 2), vm.favoritos.value)
    }

    @Test
    fun cuandoAlternaUnFavorito_entoncesPrimeroEscribeEnRoomYLuegoSincroniza() = runTest {
        val vm = vm()
        vm.toggleFavorito(4)

        assertEquals(setOf(4), vm.favoritos.value)
        coVerifyOrder {
            favoritos.alternar(4)
            vinculacion.sincronizar()
        }

        vm.toggleFavorito(4)
        assertEquals(emptySet<Int>(), vm.favoritos.value)
    }
}
