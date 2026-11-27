package cl.uc.cimuce.ui.screens.explorar

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.uc.cimuce.data.model.Proyecto
import cl.uc.cimuce.data.model.TipoContenido
import cl.uc.cimuce.data.repository.CatalogoRepository
import cl.uc.cimuce.data.repository.EstadoCatalogo
import cl.uc.cimuce.ui.UiState
import cl.uc.cimuce.ui.navigation.Rutas
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Filtros de Explorar (Req F1). tipo y q llegan como argumentos de navegación en el
 * SavedStateHandle; los cambios se guardan de vuelta ahí para sobrevivir a la recreación.
 * El filtrado lo hace Room (tipo + área + texto normalizado).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ExplorarViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val catalogo: CatalogoRepository
) : ViewModel() {

    private val _tipo = MutableStateFlow(
        savedStateHandle.get<String>(Rutas.ARG_TIPO)
            ?.let { nombre -> TipoContenido.entries.find { it.name == nombre } }
    )
    val tipo: StateFlow<TipoContenido?> = _tipo.asStateFlow()

    private val _area = MutableStateFlow(savedStateHandle.get<String>(CLAVE_AREA))
    val area: StateFlow<String?> = _area.asStateFlow()

    private val _texto = MutableStateFlow(savedStateHandle.get<String>(Rutas.ARG_Q).orEmpty())
    val texto: StateFlow<String> = _texto.asStateFlow()

    val estadoCatalogo: StateFlow<EstadoCatalogo> = catalogo.estado

    private val filtrados = combine(_tipo, _area, _texto) { tipo, area, texto -> Triple(tipo, area, texto) }
        .flatMapLatest { (tipo, area, texto) -> catalogo.observarFiltrados(tipo, area, texto) }

    val resultados: StateFlow<UiState<List<Proyecto>>> = combine(
        filtrados,
        catalogo.observarConteos(),
        catalogo.estado
    ) { lista, conteos, estado ->
        when {
            conteos.values.sum() > 0 -> UiState.Exito(lista)
            estado.esperandoPrimeraCarga -> UiState.Cargando
            else -> UiState.Error(estado.ultimoError?.mensaje ?: "No hay contenido disponible")
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Cargando)

    fun elegirTipo(tipo: TipoContenido?) {
        _tipo.value = tipo
        savedStateHandle[Rutas.ARG_TIPO] = tipo?.name
    }

    /** Las áreas son opcionales y excluyentes: tocar la activa la desactiva. */
    fun alternarArea(area: String) {
        val nueva = if (_area.value == area) null else area
        _area.value = nueva
        savedStateHandle[CLAVE_AREA] = nueva
    }

    fun cambiarTexto(texto: String) {
        _texto.value = texto
        savedStateHandle[Rutas.ARG_Q] = texto
    }

    fun limpiarFiltros() {
        elegirTipo(null)
        _area.value = null
        savedStateHandle[CLAVE_AREA] = null
        cambiarTexto("")
    }

    private val _refrescandoManual = MutableStateFlow(false)

    /** Solo el refresco pedido por el usuario (pull-to-refresh) muestra el indicador; el automático no. */
    val refrescandoManual: StateFlow<Boolean> = _refrescandoManual.asStateFlow()

    fun refrescar() {
        viewModelScope.launch {
            _refrescandoManual.value = true
            try {
                catalogo.refrescar()
            } finally {
                _refrescandoManual.value = false
            }
        }
    }

    private companion object {
        const val CLAVE_AREA = "area"
    }
}
