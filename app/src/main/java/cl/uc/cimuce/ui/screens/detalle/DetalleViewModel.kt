package cl.uc.cimuce.ui.screens.detalle

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.uc.cimuce.data.model.Integrante
import cl.uc.cimuce.data.model.Proyecto
import cl.uc.cimuce.data.repository.CatalogoRepository
import cl.uc.cimuce.ui.UiState
import cl.uc.cimuce.ui.navigation.Rutas
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Detalle de un ítem (Req F2): el id llega como argumento de navegación. */
@OptIn(ExperimentalCoroutinesApi::class)
class DetalleViewModel(
    savedStateHandle: SavedStateHandle,
    private val catalogo: CatalogoRepository
) : ViewModel() {

    private val idProyecto: Int = savedStateHandle.get<Int>(Rutas.ARG_ID_PROYECTO) ?: -1

    val proyecto: StateFlow<UiState<Proyecto>> = combine(
        catalogo.observarProyecto(idProyecto),
        catalogo.estado
    ) { proyecto, estado ->
        when {
            proyecto != null -> UiState.Exito(proyecto)
            estado.esperandoPrimeraCarga -> UiState.Cargando
            else -> UiState.Error("No encontramos este contenido")
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Cargando)

    val integrantes: StateFlow<List<Integrante>> = catalogo.observarIntegrantesDe(idProyecto)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Iniciativas de cada integrante del equipo, para el bottom sheet de relaciones (Req F3). */
    val iniciativas: StateFlow<Map<Int, List<Proyecto>>> = integrantes.flatMapLatest { equipo ->
        if (equipo.isEmpty()) {
            flowOf(emptyMap())
        } else {
            combine(equipo.map { i ->
                catalogo.observarProyectosDeIntegrante(i.idIntegrante).map { i.idIntegrante to it }
            }) { pares -> pares.toMap() }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun iniciativasDe(idIntegrante: Int): List<Proyecto> = iniciativas.value[idIntegrante].orEmpty()
}
