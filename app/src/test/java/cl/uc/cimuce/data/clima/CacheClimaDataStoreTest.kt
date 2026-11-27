package cl.uc.cimuce.data.clima

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import cl.uc.cimuce.domain.clima.Ciudad
import cl.uc.cimuce.testutil.DataStoreEnMemoria
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CacheClimaDataStoreTest {

    private val dataStore = DataStoreEnMemoria()
    private val cache by lazy { CacheClimaDataStore(dataStore) }

    @Test
    fun dadoUnArranqueNuevo_cuandoLeeLaCiudad_entoncesEsSantiagoYSePuedeCambiar() = runTest {
        assertEquals(Ciudad.SANTIAGO, cache.ciudad.first())
        cache.guardarCiudad(Ciudad.VALDIVIA)
        assertEquals(Ciudad.VALDIVIA, cache.ciudad.first())
    }

    @Test
    fun dadaUnaCiudadGuardadaQueYaNoExiste_cuandoLee_entoncesVuelveASantiago() = runTest {
        dataStore.edit { it[stringPreferencesKey("ciudad")] = "ARICA" }
        assertEquals(Ciudad.SANTIAGO, cache.ciudad.first())
    }

    @Test
    fun dadosPronosticosDeDosCiudades_cuandoSeLeen_entoncesCadaCiudadTieneElSuyo() = runTest {
        assertNull(cache.leer(Ciudad.TEMUCO))
        cache.guardar(Ciudad.TEMUCO, PronosticoGuardado("""{"t":1}""", 10L))
        cache.guardar(Ciudad.CONCEPCION, PronosticoGuardado("""{"c":2}""", 20L))

        assertEquals(PronosticoGuardado("""{"t":1}""", 10L), cache.leer(Ciudad.TEMUCO))
        assertEquals(PronosticoGuardado("""{"c":2}""", 20L), cache.leer(Ciudad.CONCEPCION))
        assertNull(cache.leer(Ciudad.SANTIAGO))
    }
}
