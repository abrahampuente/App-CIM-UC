package cl.uc.cimuce.ui

import cl.uc.cimuce.data.sync.VinculacionRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.uc.cimuce.data.model.PerfilUsuario
import cl.uc.cimuce.data.model.Proyecto
import cl.uc.cimuce.data.prefs.PreferenciasRepository
import cl.uc.cimuce.data.repository.CatalogoRepository
import cl.uc.cimuce.data.repository.FavoritoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Sesión sin login: el perfil elegido en el onboarding define si se muestra el onboarding. */
sealed interface EstadoSesion {
    data object Cargando : EstadoSesion
    data object SinPerfil : EstadoSesion
    data class ConPerfil(val perfil: PerfilUsuario) : EstadoSesion
}

/** Estado global de la sesión, compartido a nivel de Activity (perfil y favoritos). */
class AppViewModel(
    private val catalogo: CatalogoRepository,
    private val favoritosRepo: FavoritoRepository,
    private val preferencias: PreferenciasRepository,
    private val vinculacion: VinculacionRepository
) : ViewModel() {

    val sesion: StateFlow<EstadoSesion> = preferencias.perfil
        .map { perfil -> perfil?.let { EstadoSesion.ConPerfil(it) } ?: EstadoSesion.SinPerfil }
        .stateIn(viewModelScope, SharingStarted.Eagerly, EstadoSesion.Cargando)

    val perfil: StateFlow<PerfilUsuario?> = preferencias.perfil
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val idsFavoritos: StateFlow<List<Int>> = favoritosRepo.favoritos
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favoritos: StateFlow<Set<Int>> = idsFavoritos
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    private val catalogoCompleto: StateFlow<List<Proyecto>> = catalogo.observarTodos()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** "Mis guardados": proyectos favoritos, del más reciente al más antiguo. */
    val guardados: StateFlow<List<Proyecto>> = combine(idsFavoritos, catalogoCompleto) { ids, todos ->
        val porId = todos.associateBy { it.idProyecto }
        ids.mapNotNull(porId::get)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        // Refresco al abrir la app; si falla y Room está vacío, el repositorio carga el seed local.
        viewModelScope.launch { catalogo.refrescar() }
        // Y sube/baja solicitudes, favoritos y escaneos pendientes.
        vinculacion.sincronizarEnSegundoPlano()
    }

    fun elegirPerfil(perfil: PerfilUsuario) {
        viewModelScope.launch { preferencias.guardarPerfil(perfil) }
    }

    fun toggleFavorito(id: Int) {
        viewModelScope.launch {
            favoritosRepo.alternar(id) // Room primero: la UI responde al instante
            vinculacion.sincronizar() // luego al servidor (si no hay red queda pendiente)
        }
    }
}
