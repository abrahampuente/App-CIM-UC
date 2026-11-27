package cl.uc.cimuce.ui

/** Estado de carga de una pantalla. */
sealed interface UiState<out T> {
    data object Cargando : UiState<Nothing>
    data class Exito<out T>(val datos: T) : UiState<T>
    data class Error(val mensaje: String) : UiState<Nothing>
}
