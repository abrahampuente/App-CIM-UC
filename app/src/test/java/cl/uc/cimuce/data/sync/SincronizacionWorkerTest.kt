package cl.uc.cimuce.data.sync

import androidx.work.ListenableWorker.Result
import cl.uc.cimuce.data.remote.ApiError
import cl.uc.cimuce.data.remote.Resultado
import cl.uc.cimuce.data.remote.TipoError
import org.junit.Assert.assertEquals
import org.junit.Test

/** Qué le responde el Worker a WorkManager según el resultado de la pasada de sincronización. */
class SincronizacionWorkerTest {

    private fun error(tipo: TipoError) = Resultado.Error(ApiError(tipo, "x"))

    @Test
    fun dadaUnaPasadaExitosa_entoncesSuccess() {
        assertEquals(Result.success(), SincronizacionWorker.resultadoDeTrabajo(Resultado.Exito(Unit)))
    }

    @Test
    fun dadoSinConexionOServidorCaido_entoncesRetryConBackoff() {
        assertEquals(Result.retry(), SincronizacionWorker.resultadoDeTrabajo(error(TipoError.SIN_CONEXION)))
        assertEquals(Result.retry(), SincronizacionWorker.resultadoDeTrabajo(error(TipoError.SERVIDOR)))
    }

    @Test
    fun dadoUnErrorQueNoSeArreglaReintentando_entoncesSuccessParaNoReintentarEnBucle() {
        listOf(TipoError.VALIDACION, TipoError.NO_ENCONTRADO, TipoError.CONFLICTO).forEach {
            assertEquals(it.name, Result.success(), SincronizacionWorker.resultadoDeTrabajo(error(it)))
        }
    }
}
