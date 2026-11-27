package cl.uc.cimuce

import android.app.Application
import android.util.Log
import cl.uc.cimuce.di.AppContainer
import cl.uc.cimuce.di.AppContainerImpl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

class CimuceApplication : Application() {

    lateinit var container: AppContainer
        private set

    /** Vive mientras viva el proceso: refrescos disparados por la red, no por una pantalla. */
    private val scopeApp = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        container = AppContainerImpl(this)
        refrescarAlRecuperarConexion()
    }

    /** El primer valor es el estado actual (el refresco de apertura lo hace AppViewModel); luego, cada reconexión. */
    private fun refrescarAlRecuperarConexion() {
        scopeApp.launch {
            container.monitorConexion.conectado
                .drop(1)
                .filter { it }
                .collect {
                    Log.i("CimuceApplication", "Conexión recuperada: refrescando catálogo")
                    container.catalogoRepository.refrescar()
                }
        }
    }
}
