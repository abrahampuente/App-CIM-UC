package cl.uc.cimuce.ui.screens.solicitud

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.uc.cimuce.data.model.PerfilUsuario
import cl.uc.cimuce.data.model.Proyecto
import cl.uc.cimuce.data.prefs.PreferenciasRepository
import cl.uc.cimuce.data.repository.CatalogoRepository
import cl.uc.cimuce.data.sync.ResultadoEnvio
import cl.uc.cimuce.data.sync.VinculacionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.Serializable

/** Cómo se abre el formulario: nuevo (con proyecto y mensaje opcionales) o editando una solicitud. */
data class AperturaFormulario(
    val idProyecto: Int? = null,
    val mensaje: String = "",
    val localIdEdicion: Long? = null
) : Serializable

/** Lo que muestra el DialogExito al terminar. */
data class ResultadoFormulario(val titulo: String, val mensaje: String) : Serializable

data class EstadoFormulario(
    val campos: CamposSolicitud = CamposSolicitud(),
    /** Campos que el usuario ya visitó: su error se muestra al perder el foco. */
    val tocados: Set<CampoSolicitud> = emptySet(),
    /** Tras intentar enviar se muestran todos los errores. */
    val intentoEnviar: Boolean = false,
    /** Errores 400 del backend por campo; se borran al editar ese campo. */
    val erroresServidor: Map<CampoSolicitud, String> = emptyMap(),
    val enviando: Boolean = false,
    val localIdEdicion: Long? = null,
    val esCreacion: Boolean = true,
    val mensajeGeneral: String? = null,
    val resultado: ResultadoFormulario? = null
) {
    val erroresLocales: Map<CampoSolicitud, String> get() = ValidadorSolicitud.validar(campos)

    fun errorDe(campo: CampoSolicitud): String? =
        (if (intentoEnviar || campo in tocados) erroresLocales[campo] else null) ?: erroresServidor[campo]

    val textoBoton: String get() = if (localIdEdicion != null && !esCreacion) "Guardar cambios" else "Enviar solicitud"
    val titulo: String get() = if (esCreacion) "Nueva solicitud" else "Editar solicitud"
}

class FormularioSolicitudViewModel(
    private val vinculacion: VinculacionRepository,
    catalogo: CatalogoRepository,
    private val preferencias: PreferenciasRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoFormulario())
    val estado: StateFlow<EstadoFormulario> = _estado.asStateFlow()

    /** Para el selector "Proyecto relacionado". */
    val proyectos: StateFlow<List<Proyecto>> = catalogo.observarTodos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Se llama cada vez que se abre el sheet: limpia lo anterior y precarga según la apertura. */
    fun iniciar(apertura: AperturaFormulario) {
        val edicion = apertura.localIdEdicion
        _estado.value = EstadoFormulario(localIdEdicion = edicion, esCreacion = edicion == null)
        viewModelScope.launch {
            if (edicion != null) {
                val s = vinculacion.observarSolicitud(edicion).firstOrNull() ?: return@launch
                _estado.update {
                    it.copy(
                        campos = CamposSolicitud(
                            s.datos.nombre, s.datos.organizacion, s.datos.email, s.datos.perfil, s.datos.idProyecto, s.datos.mensaje
                        ),
                        erroresServidor = mapearCampos(s.camposError).first,
                        mensajeGeneral = s.errorSync
                    )
                }
            } else {
                val perfil = preferencias.perfil.first()
                _estado.update {
                    it.copy(campos = CamposSolicitud(perfil = perfil, idProyecto = apertura.idProyecto, mensaje = apertura.mensaje))
                }
            }
        }
    }

    fun cambiarNombre(valor: String) = editar(CampoSolicitud.NOMBRE) { it.copy(nombre = valor) }
    fun cambiarOrganizacion(valor: String) = editar(CampoSolicitud.ORGANIZACION) { it.copy(organizacion = valor) }
    fun cambiarEmail(valor: String) = editar(CampoSolicitud.EMAIL) { it.copy(email = valor) }
    fun cambiarPerfil(valor: PerfilUsuario) = editar(CampoSolicitud.PERFIL) { it.copy(perfil = valor) }
    fun cambiarProyecto(valor: Int?) = editar(CampoSolicitud.PROYECTO) { it.copy(idProyecto = valor) }
    fun cambiarMensaje(valor: String) = editar(CampoSolicitud.MENSAJE) { it.copy(mensaje = valor) }

    fun perderFoco(campo: CampoSolicitud) = _estado.update { it.copy(tocados = it.tocados + campo) }

    /** Con algún error local no sale ninguna request: solo se marcan los campos. */
    fun enviar() {
        val actual = _estado.value
        if (actual.enviando) return
        _estado.update { it.copy(intentoEnviar = true, mensajeGeneral = null) }
        if (actual.erroresLocales.isNotEmpty()) return

        val datos = actual.campos.aDatos()
        _estado.update { it.copy(enviando = true) }
        viewModelScope.launch {
            val edicion = actual.localIdEdicion
            val resultado = if (edicion != null) vinculacion.actualizarSolicitud(edicion, datos)
            else vinculacion.crearSolicitud(datos)
            _estado.update { aplicar(it, resultado) }
        }
    }

    /** El sheet ya mostró el resultado (cerró y abrió el DialogExito). */
    fun consumirResultado() = _estado.update { it.copy(resultado = null) }

    private fun editar(campo: CampoSolicitud, cambio: (CamposSolicitud) -> CamposSolicitud) =
        _estado.update { it.copy(campos = cambio(it.campos), erroresServidor = it.erroresServidor - campo) }

    private fun aplicar(e: EstadoFormulario, r: ResultadoEnvio): EstadoFormulario = when (r) {
        is ResultadoEnvio.Enviada -> e.copy(
            enviando = false,
            resultado = if (e.esCreacion) ResultadoFormulario("¡Solicitud enviada con éxito!", "El equipo de CIM UC revisará tu requerimiento")
            else ResultadoFormulario("¡Cambios guardados!", "Tu solicitud se actualizó en el servidor")
        )
        is ResultadoEnvio.Pendiente -> e.copy(
            enviando = false,
            resultado = ResultadoFormulario("Solicitud guardada", "Guardada · se enviará al recuperar conexión")
        )
        is ResultadoEnvio.Rechazada -> {
            // Queda guardada con el error: desde aquí el formulario la edita (no crea otra).
            val (porCampo, otros) = mapearCampos(r.campos)
            e.copy(
                enviando = false,
                localIdEdicion = r.localId,
                erroresServidor = porCampo,
                mensajeGeneral = (listOf(r.mensaje) + otros).joinToString(" · ")
            )
        }
        is ResultadoEnvio.Conflicto -> e.copy(enviando = false, mensajeGeneral = r.mensaje)
        is ResultadoEnvio.Fallida -> e.copy(enviando = false, mensajeGeneral = r.mensaje)
    }

    /** Errores del backend → campos del formulario; los que no son de un campo visible van al mensaje general. */
    private fun mapearCampos(campos: Map<String, String>): Pair<Map<CampoSolicitud, String>, List<String>> {
        val porCampo = mutableMapOf<CampoSolicitud, String>()
        val otros = mutableListOf<String>()
        campos.forEach { (clave, mensaje) ->
            val campo = CampoSolicitud.deServidor(clave)
            if (campo != null) porCampo[campo] = mensaje.replaceFirstChar { it.uppercase() }
            else otros += "$clave: $mensaje"
        }
        return porCampo to otros
    }
}
