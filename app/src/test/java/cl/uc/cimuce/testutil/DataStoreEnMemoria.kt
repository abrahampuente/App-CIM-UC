package cl.uc.cimuce.testutil

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * DataStore<Preferences> en memoria con la misma garantía que el real: updateData (y por lo tanto edit)
 * es atómico y serializado. Se usa en vez del archivo real porque en Windows el rename del .tmp de
 * DataStore falla de forma intermitente entre escrituras seguidas (tests inestables).
 */
class DataStoreEnMemoria(inicial: Preferences = emptyPreferences()) : DataStore<Preferences> {
    private val estado = MutableStateFlow(inicial)
    private val mutex = Mutex()

    override val data: Flow<Preferences> = estado

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
        mutex.withLock { transform(estado.value).also { estado.value = it } }
}
