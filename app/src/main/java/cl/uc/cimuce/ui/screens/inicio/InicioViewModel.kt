package cl.uc.cimuce.ui.screens.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.uc.cimuce.data.model.Novedad
import cl.uc.cimuce.data.model.PerfilUsuario
import cl.uc.cimuce.data.model.Proyecto
import cl.uc.cimuce.data.model.TipoContenido
import cl.uc.cimuce.data.repository.CatalogoRepository
import cl.uc.cimuce.data.repository.EstadoCatalogo
import cl.uc.cimuce.ui.UiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class InicioUiState(
    val perfil: PerfilUsuario? = null,
    val recomendados: List<Proyecto> = emptyList(),
    val conteos: Map<TipoContenido, Int> = emptyMap(),
    val novedadDestacada: Novedad? = null,
    val recientes: List<Proyecto> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class InicioViewModel(private val catalogo: CatalogoRepository) : ViewModel() {

    private val perfil = MutableStateFlow<PerfilUsuario?>(null)

    /** Para el banner "Sin conexión" y el indicador del pull-to-refresh. */
    val estadoCatalogo: StateFlow<EstadoCatalogo> = catalogo.estado

    private val recomendados = perfil.flatMapLatest { p ->
        if (p == null) flowOf(null to emptyList()) else catalogo.observarRecomendados(p).map { p to it }
    }

    val uiState: StateFlow<UiState<InicioUiState>> = combine(
        recomendados,
        catalogo.observarConteos(),
        catalogo.observarNovedades(),
        catalogo.observarRecientes(3),
        catalogo.estado
    ) { (perfilActual, recomendadosPerfil), conteos, novedades, recientes, estado ->
        when {
            conteos.values.sum() > 0 -> UiState.Exito(
                InicioUiState(
                    perfil = perfilActual,
                    recomendados = recomendadosPerfil,
                    conteos = conteos,
                    novedadDestacada = novedades.firstOrNull(),
                    recientes = recientes
                )
            )
            estado.esperandoPrimeraCarga -> UiState.Cargando
            else -> UiState.Error(estado.ultimoError?.mensaje ?: "No hay contenido disponible")
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Cargando)

    /** El perfil vive en AppViewModel; aquí solo se recalculan sus recomendados. */
    fun actualizarPerfil(nuevo: PerfilUsuario?) {
        perfil.value = nuevo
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
}
