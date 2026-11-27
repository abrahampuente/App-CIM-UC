package cl.uc.cimuce.data.clima

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cl.uc.cimuce.domain.clima.Ciudad
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

/** Última respuesta de Open-Meteo de una ciudad (JSON tal cual) y cuándo se descargó. */
data class PronosticoGuardado(val json: String, val descargadoEn: Long)

/** Caché del clima, separado de Room y de los datos de los microservicios. */
interface CacheClima {
    val ciudad: Flow<Ciudad>
    suspend fun guardarCiudad(ciudad: Ciudad)
    suspend fun guardar(ciudad: Ciudad, pronostico: PronosticoGuardado)
    suspend fun leer(ciudad: Ciudad): PronosticoGuardado?
}

private val Context.climaDataStore: DataStore<Preferences> by preferencesDataStore(name = "clima_prefs")

class CacheClimaDataStore(private val dataStore: DataStore<Preferences>) : CacheClima {

    constructor(context: Context) : this(context.applicationContext.climaDataStore)

    private val datos = dataStore.data.catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }

    override val ciudad: Flow<Ciudad> = datos.map { prefs ->
        prefs[CLAVE_CIUDAD]?.let { nombre -> Ciudad.entries.find { it.name == nombre } } ?: Ciudad.SANTIAGO
    }

    override suspend fun guardarCiudad(ciudad: Ciudad) {
        dataStore.edit { it[CLAVE_CIUDAD] = ciudad.name }
    }

    override suspend fun guardar(ciudad: Ciudad, pronostico: PronosticoGuardado) {
        dataStore.edit {
            it[claveJson(ciudad)] = pronostico.json
            it[claveFecha(ciudad)] = pronostico.descargadoEn
        }
    }

    override suspend fun leer(ciudad: Ciudad): PronosticoGuardado? {
        val prefs = datos.first()
        val json = prefs[claveJson(ciudad)] ?: return null
        return PronosticoGuardado(json, prefs[claveFecha(ciudad)] ?: 0L)
    }

    private companion object {
        val CLAVE_CIUDAD = stringPreferencesKey("ciudad")
        fun claveJson(c: Ciudad) = stringPreferencesKey("pronostico_${c.name}")
        fun claveFecha(c: Ciudad) = longPreferencesKey("descargado_${c.name}")
    }
}
