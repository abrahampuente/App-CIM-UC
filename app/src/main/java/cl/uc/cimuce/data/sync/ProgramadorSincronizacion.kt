package cl.uc.cimuce.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import cl.uc.cimuce.CimuceApplication
import cl.uc.cimuce.data.remote.Resultado
import cl.uc.cimuce.data.remote.TipoError
import java.util.concurrent.TimeUnit

/** Agenda un envío de pendientes que sobrevive a que la app pase a segundo plano. */
interface ProgramadorSincronizacion {
    fun programar()
}

/**
 * OneTimeWorkRequest único (KEEP: nunca hay dos en cola), solo con red (CONNECTED)
 * y reintentos con backoff exponencial mientras el servidor no responda.
 */
class ProgramadorWorkManager(private val context: Context) : ProgramadorSincronizacion {

    override fun programar() {
        val solicitud = OneTimeWorkRequestBuilder<SincronizacionWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_INICIAL_S, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(NOMBRE_TRABAJO, ExistingWorkPolicy.KEEP, solicitud)
    }

    companion object {
        const val NOMBRE_TRABAJO = "sincronizacion-vinculacion"
        private const val BACKOFF_INICIAL_S = 15L
    }
}

class SincronizacionWorker(contexto: Context, parametros: WorkerParameters) : CoroutineWorker(contexto, parametros) {

    override suspend fun doWork(): Result {
        val repositorio = (applicationContext as CimuceApplication).container.vinculacionRepository
        return resultadoDeTrabajo(repositorio.sincronizar())
    }

    companion object {
        private val REINTENTABLES = setOf(TipoError.SIN_CONEXION, TipoError.SERVIDOR)

        /** Sin red o servidor caído: WorkManager reintenta con backoff exponencial; lo demás no se arregla reintentando. */
        fun resultadoDeTrabajo(resultado: Resultado<Unit>): Result = when (resultado) {
            is Resultado.Exito -> Result.success()
            is Resultado.Error -> if (resultado.error.tipo in REINTENTABLES) Result.retry() else Result.success()
        }
    }
}
