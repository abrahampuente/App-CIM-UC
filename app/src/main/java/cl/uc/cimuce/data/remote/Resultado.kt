package cl.uc.cimuce.data.remote

/** Categorías de error que la UI sabe explicar. */
enum class TipoError {
    SIN_CONEXION,
    NO_ENCONTRADO,
    VALIDACION,
    CONFLICTO,
    SERVIDOR
}

/** Error de una llamada: mensaje amigable y, si es de validación, el error por campo del backend. */
data class ApiError(
    val tipo: TipoError,
    val mensaje: String,
    val campos: Map<String, String> = emptyMap(),
    val status: Int? = null
)

/** Resultado de una operación remota sin lanzar excepciones hacia la UI. */
sealed interface Resultado<out T> {
    data class Exito<out T>(val datos: T) : Resultado<T>
    data class Error(val error: ApiError) : Resultado<Nothing>
}

inline fun <T, R> Resultado<T>.map(transformar: (T) -> R): Resultado<R> = when (this) {
    is Resultado.Exito -> Resultado.Exito(transformar(datos))
    is Resultado.Error -> this
}
