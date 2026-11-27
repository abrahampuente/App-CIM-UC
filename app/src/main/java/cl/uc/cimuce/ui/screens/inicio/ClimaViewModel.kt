package cl.uc.cimuce.ui.screens.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.uc.cimuce.data.clima.ClimaRepository
import cl.uc.cimuce.data.remote.Resultado
import cl.uc.cimuce.domain.clima.Ciudad
import cl.uc.cimuce.domain.clima.ClimaMadera
import cl.uc.cimuce.ui.UiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EstadoClima(
    val ciudad: Ciudad = Ciudad.SANTIAGO,
    val contenido: UiState<ClimaMadera> = UiState.Cargando
)

/** Tarjeta "Condiciones para la madera hoy": independiente del catálogo y de los microservicios. */
class ClimaViewModel(private val repositorio: ClimaRepository) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoClima())
    val estado: StateFlow<EstadoClima> = _estado.asStateFlow()

    private var carga: Job? = null

    init {
        // La ciudad persistida en clima_prefs manda: al iniciar y cada vez que cambia se recarga.
        viewModelScope.launch {
            repositorio.ciudad.distinctUntilChanged().collect { ciudad ->
                _estado.update { it.copy(ciudad = ciudad) }
                cargar(ciudad, mostrarCarga = true)
            }
        }
    }

    fun seleccionarCiudad(ciudad: Ciudad) {
        if (ciudad == _estado.value.ciudad) return
        _estado.value = EstadoClima(ciudad = ciudad, contenido = UiState.Cargando)
        viewModelScope.launch { repositorio.cambiarCiudad(ciudad) }
    }

    /** Pull-to-refresh, "Reintentar" y al volver a Inicio: mantiene los datos visibles mientras recarga. */
    fun refrescar() = cargar(_estado.value.ciudad, mostrarCarga = _estado.value.contenido !is UiState.Exito)

    /** Al entrar a Inicio: si la primera carga aún no termina, no se duplica. */
    fun alAbrir() {
        if (_estado.value.contenido !is UiState.Cargando) refrescar()
    }

    private fun cargar(ciudad: Ciudad, mostrarCarga: Boolean) {
        carga?.cancel()
        if (mostrarCarga) _estado.update { it.copy(contenido = UiState.Cargando) }
        carga = viewModelScope.launch {
            val contenido = when (val r = repositorio.obtener(ciudad)) {
                is Resultado.Exito -> UiState.Exito(r.datos)
                is Resultado.Error -> UiState.Error(r.error.mensaje)
            }
            _estado.update { if (it.ciudad == ciudad) it.copy(contenido = contenido) else it }
        }
    }
}
