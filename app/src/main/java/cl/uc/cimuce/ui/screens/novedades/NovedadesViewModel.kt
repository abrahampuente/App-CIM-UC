package cl.uc.cimuce.ui.screens.novedades

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.uc.cimuce.data.model.Novedad
import cl.uc.cimuce.data.repository.CatalogoRepository
import cl.uc.cimuce.ui.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class NovedadesViewModel(private val catalogo: CatalogoRepository) : ViewModel() {

    val novedades: StateFlow<UiState<List<Novedad>>> = combine(
        catalogo.observarNovedades(),
        catalogo.estado
    ) { lista, estado ->
        when {
            lista.isNotEmpty() -> UiState.Exito(lista)
            estado.esperandoPrimeraCarga -> UiState.Cargando
            else -> UiState.Error(estado.ultimoError?.mensaje ?: "No hay novedades disponibles")
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Cargando)

    private val _expandidas = MutableStateFlow<Set<Int>>(emptySet())
    val expandidas: StateFlow<Set<Int>> = _expandidas.asStateFlow()

    fun alternar(idNovedad: Int) {
        _expandidas.update { if (idNovedad in it) it - idNovedad else it + idNovedad }
    }

    fun refrescar() {
        viewModelScope.launch { catalogo.refrescar() }
    }
}
