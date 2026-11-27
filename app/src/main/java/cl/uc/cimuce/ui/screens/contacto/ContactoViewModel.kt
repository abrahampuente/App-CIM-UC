package cl.uc.cimuce.ui.screens.contacto

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.uc.cimuce.data.model.Solicitud
import cl.uc.cimuce.data.repository.CatalogoRepository
import cl.uc.cimuce.data.sync.VinculacionRepository
import cl.uc.cimuce.ui.UiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Solicitud con el título de su proyecto (si tiene) para la tarjeta. */
data class SolicitudItem(val solicitud: Solicitud, val tituloProyecto: String?)

/**
 * "Mis solicitudes" en Contacto. El formulario vive en FormularioSolicitudSheet (su propio ViewModel).
 * Eliminar espera 5 s (Snackbar "Deshacer") antes de ejecutarse; si se sale de la pantalla, se ejecuta igual.
 */
class ContactoViewModel(
    private val vinculacion: VinculacionRepository,
    catalogo: CatalogoRepository,
    /** Scope de la app: una eliminación confirmada no se pierde si el ViewModel se destruye. */
    private val scopeApp: CoroutineScope
) : ViewModel() {

    private val ocultas = MutableStateFlow<Set<Long>>(emptySet())
    private val eliminacionesProgramadas = mutableMapOf<Long, Job>()

    val solicitudes: StateFlow<UiState<List<SolicitudItem>>> = combine(
        vinculacion.solicitudes,
        catalogo.observarTodos(),
        ocultas
    ) { lista, proyectos, ocultasAhora ->
        val titulos = proyectos.associate { it.idProyecto to it.titulo }
        UiState.Exito(
            lista.filter { it.localId !in ocultasAhora }
                .map { SolicitudItem(it, it.datos.idProyecto?.let(titulos::get)) }
        ) as UiState<List<SolicitudItem>>
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Cargando)

    /** Mensajes del motor de sincronización (p. ej. una edición revertida por 409). */
    val avisos: SharedFlow<String> = vinculacion.avisos

    private val _refrescando = MutableStateFlow(false)
    val refrescando: StateFlow<Boolean> = _refrescando.asStateFlow()

    /** Al entrar a Contacto se traen los cambios de estado hechos en el servidor. */
    fun alEntrar() = vinculacion.sincronizarEnSegundoPlano()

    fun refrescar() {
        viewModelScope.launch {
            _refrescando.value = true
            try {
                vinculacion.sincronizar()
            } finally {
                _refrescando.value = false
            }
        }
    }

    /** Oculta la tarjeta y la elimina de verdad a los 5 s, salvo que se llame a [deshacer]. */
    fun eliminarConDeshacer(localId: Long) {
        ocultas.update { it + localId }
        eliminacionesProgramadas[localId] = viewModelScope.launch {
            delay(ESPERA_DESHACER_MS)
            ejecutarEliminacion(localId)
        }
    }

    fun deshacer(localId: Long) {
        eliminacionesProgramadas.remove(localId)?.cancel()
        ocultas.update { it - localId }
    }

    private fun ejecutarEliminacion(localId: Long) {
        eliminacionesProgramadas.remove(localId)
        scopeApp.launch {
            vinculacion.eliminarSolicitud(localId)
            ocultas.update { it - localId }
        }
    }

    override fun onCleared() {
        // Las que estaban esperando el "Deshacer" ya fueron confirmadas por el usuario.
        eliminacionesProgramadas.keys.toList().forEach { id -> scopeApp.launch { vinculacion.eliminarSolicitud(id) } }
        eliminacionesProgramadas.clear()
    }

    companion object {
        const val ESPERA_DESHACER_MS = 5_000L
    }
}
