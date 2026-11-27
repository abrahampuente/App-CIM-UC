package cl.uc.cimuce.data.prefs

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import cl.uc.cimuce.data.model.PerfilUsuario
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import cl.uc.cimuce.testutil.DataStoreEnMemoria
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.UUID

/** Perfil, dispositivoId y última sincronización sobre un DataStore en memoria (mismas garantías de edit). */
class DataStorePreferenciasTest {

    private val dataStore = DataStoreEnMemoria()
    private val prefs by lazy { DataStorePreferencias(dataStore) }

    @Test
    fun dadoUnArranqueNuevo_cuandoLeeElPerfil_entoncesEsNullHastaElOnboarding() = runTest {
        assertNull(prefs.perfil.first())
        prefs.guardarPerfil(PerfilUsuario.ACADEMIA)
        assertEquals(PerfilUsuario.ACADEMIA, prefs.perfil.first())
    }

    @Test
    fun dadoUnPerfilGuardadoQueYaNoExiste_cuandoLee_entoncesLoTrataComoSinPerfil() = runTest {
        dataStore.edit { it[stringPreferencesKey("perfil")] = "PERFIL_ANTIGUO" }
        assertNull(prefs.perfil.first())
    }

    @Test
    fun dadoUnDispositivoNuevo_cuandoPideElId_entoncesGeneraUnUuidUnaSolaVez() = runTest {
        val primero = prefs.dispositivoId()
        UUID.fromString(primero) // es un UUID válido
        assertEquals(primero, prefs.dispositivoId())
        assertEquals("otra instancia sobre el mismo DataStore ve el mismo id", primero, DataStorePreferencias(dataStore).dispositivoId())
    }

    @Test
    fun dadasVariasLlamadasSimultaneas_cuandoPidenElId_entoncesTodasObtienenElMismo() = runTest {
        val ids = (1..8).map { async { prefs.dispositivoId() } }.awaitAll()
        assertEquals(1, ids.toSet().size)
    }

    @Test
    fun cuandoRegistraUnaSincronizacion_entoncesSeLeeLaMismaFecha() = runTest {
        assertNull(prefs.ultimaSincronizacion.first())
        prefs.registrarSincronizacion(1_700_000_000_000L)
        assertEquals(1_700_000_000_000L, prefs.ultimaSincronizacion.first())
    }
}
