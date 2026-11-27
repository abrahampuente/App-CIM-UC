package cl.uc.cimuce.data.remote

import cl.uc.cimuce.data.remote.dto.ErrorDto
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/**
 * Ejecuta una llamada de Retrofit y la convierte en [Resultado]:
 * - IOException (sin red, servidor apagado, timeout) → SIN_CONEXION
 * - HTTP 400/404/409 → VALIDACION / NO_ENCONTRADO / CONFLICTO, con el {mensaje, campos} del backend
 * - cualquier otro HTTP o JSON inesperado → SERVIDOR
 */
suspend fun <T> llamar(json: Json, bloque: suspend () -> T): Resultado<T> = try {
    Resultado.Exito(bloque())
} catch (e: CancellationException) {
    throw e
} catch (e: HttpException) {
    Resultado.Error(errorDeHttp(json, e.code(), e.response()?.errorBody()?.string()))
} catch (e: IOException) {
    Resultado.Error(ApiError(TipoError.SIN_CONEXION, MENSAJE_SIN_CONEXION))
} catch (e: SerializationException) {
    Resultado.Error(ApiError(TipoError.SERVIDOR, MENSAJE_RESPUESTA_INVALIDA))
} catch (e: IllegalArgumentException) {
    // kotlinx.serialization lanza IllegalArgumentException en algunos errores de formato
    Resultado.Error(ApiError(TipoError.SERVIDOR, MENSAJE_RESPUESTA_INVALIDA))
}

/** Para endpoints sin cuerpo (DELETE → 204): un código no exitoso también es error. */
suspend fun llamarSinCuerpo(json: Json, bloque: suspend () -> Response<Unit>): Resultado<Unit> =
    when (val r = llamar(json, bloque)) {
        is Resultado.Error -> r
        is Resultado.Exito -> if (r.datos.isSuccessful) Resultado.Exito(Unit)
        else Resultado.Error(errorDeHttp(json, r.datos.code(), r.datos.errorBody()?.string()))
    }

/** Traduce el cuerpo de error uniforme del backend a [ApiError]. */
fun errorDeHttp(json: Json, codigo: Int, cuerpo: String?): ApiError {
    val dto = cuerpo?.takeIf { it.isNotBlank() }?.let {
        runCatching { json.decodeFromString(ErrorDto.serializer(), it) }.getOrNull()
    }
    val tipo = when (codigo) {
        400, 422 -> TipoError.VALIDACION
        404 -> TipoError.NO_ENCONTRADO
        409 -> TipoError.CONFLICTO
        else -> TipoError.SERVIDOR
    }
    val mensaje = dto?.mensaje?.takeIf { it.isNotBlank() } ?: when (tipo) {
        TipoError.VALIDACION -> "Revisa los datos ingresados"
        TipoError.NO_ENCONTRADO -> "No encontramos lo que buscabas"
        TipoError.CONFLICTO -> "La operación no se puede completar"
        else -> MENSAJE_SERVIDOR
    }
    return ApiError(tipo, mensaje, dto?.campos.orEmpty(), codigo)
}

const val MENSAJE_SIN_CONEXION = "Sin conexión con el servidor"
const val MENSAJE_SERVIDOR = "El servidor tuvo un problema. Intenta nuevamente."
private const val MENSAJE_RESPUESTA_INVALIDA = "Respuesta inesperada del servidor"
