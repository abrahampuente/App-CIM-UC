package cl.uc.cimuce

import android.app.Application
import android.util.Log
import cl.uc.cimuce.di.AppContainer
import cl.uc.cimuce.di.AppContainerImpl
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

class CimuceApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainerImpl(this)
        refrescarAlRecuperarConexion()
    }

    /** El primer valor es el estado actual (el refresco de apertura lo hace AppViewModel); luego, cada reconexión. */
    private fun refrescarAlRecuperarConexion() {
        container.scopeApp.launch {
            container.monitorConexion.conectado
                .drop(1)
                .filter { it }
                .collect {
                    Log.i("CimuceApplication", "Conexión recuperada: refrescando catálogo y sincronizando pendientes")
                    container.catalogoRepository.refrescar()
                    container.vinculacionRepository.sincronizar()
                }
        }
    }
}
