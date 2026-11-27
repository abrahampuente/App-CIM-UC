package cl.uc.cimuce.data.red

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onEach
import android.util.Log

/** Emite true/false cuando el dispositivo gana o pierde red (para refrescar al recuperar conexión). */
interface MonitorConexion {
    val conectado: Flow<Boolean>
}

class MonitorConexionAndroid(context: Context) : MonitorConexion {

    private val connectivity = context.getSystemService(ConnectivityManager::class.java)

    override val conectado: Flow<Boolean> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(true)
            }

            // Con registerDefaultNetworkCallback, onLost = se perdió la red por defecto. Se emite false
            // de inmediato: consultar activeNetwork aquí puede seguir diciendo "true" un instante y la
            // transición se perdería en distinctUntilChanged. Si otra red toma el relevo, llega onAvailable.
            override fun onLost(network: Network) {
                trySend(false)
            }
        }
        trySend(hayRed())
        connectivity.registerDefaultNetworkCallback(callback)
        awaitClose { connectivity.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged().onEach { Log.d("MonitorConexion", "conectado=$it") }

    private fun hayRed(): Boolean = connectivity.getNetworkCapabilities(connectivity.activeNetwork)
        ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
}
