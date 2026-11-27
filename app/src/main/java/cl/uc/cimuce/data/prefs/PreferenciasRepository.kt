package cl.uc.cimuce.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cl.uc.cimuce.data.model.PerfilUsuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.util.UUID

/** Preferencias del usuario (no hay login): perfil, identificador del dispositivo y última sincronización. */
interface PreferenciasRepository {
    /** null mientras el usuario no elige perfil en el onboarding. */
    val perfil: Flow<PerfilUsuario?>
    suspend fun guardarPerfil(perfil: PerfilUsuario)

    /** UUID generado una sola vez; identifica a este dispositivo ante ms-vinculacion. */
    suspend fun dispositivoId(): String

    val ultimaSincronizacion: Flow<Long?>
    suspend fun registrarSincronizacion(epochMillis: Long)
}

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "preferencias")

class DataStorePreferencias(private val dataStore: DataStore<Preferences>) : PreferenciasRepository {

    constructor(context: Context) : this(context.applicationContext.dataStore)

    private val datos: Flow<Preferences> = dataStore.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    override val perfil: Flow<PerfilUsuario?> = datos.map { prefs ->
        prefs[CLAVE_PERFIL]?.let { nombre -> PerfilUsuario.entries.find { it.name == nombre } }
    }

    override suspend fun guardarPerfil(perfil: PerfilUsuario) {
        dataStore.edit { it[CLAVE_PERFIL] = perfil.name }
    }

    override suspend fun dispositivoId(): String {
        datos.first()[CLAVE_DISPOSITIVO]?.let { return it }
        // edit es atómico: si dos llamadas compiten, solo la primera genera el UUID.
        val prefs = dataStore.edit { if (it[CLAVE_DISPOSITIVO] == null) it[CLAVE_DISPOSITIVO] = UUID.randomUUID().toString() }
        return prefs[CLAVE_DISPOSITIVO]!!
    }

    override val ultimaSincronizacion: Flow<Long?> = datos.map { it[CLAVE_SINCRONIZACION] }

    override suspend fun registrarSincronizacion(epochMillis: Long) {
        dataStore.edit { it[CLAVE_SINCRONIZACION] = epochMillis }
    }

    private companion object {
        val CLAVE_PERFIL = stringPreferencesKey("perfil")
        val CLAVE_DISPOSITIVO = stringPreferencesKey("dispositivo_id")
        val CLAVE_SINCRONIZACION = longPreferencesKey("ultima_sincronizacion")
    }
}
