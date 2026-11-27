package cl.uc.cimuce.ui.screens.escaner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.uc.cimuce.data.model.Proyecto
import cl.uc.cimuce.data.remote.Resultado
import cl.uc.cimuce.data.remote.TipoError
import cl.uc.cimuce.data.repository.CatalogoRepository
import cl.uc.cimuce.data.repository.FeriaRepository
import cl.uc.cimuce.data.sync.VinculacionRepository
import cl.uc.cimuce.domain.qr.QrParser
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Máquina de estados del escáner:
 * SinPermiso → Escaneando → Resolviendo → Exito | YaGuardado | Error → Escaneando.
 * Error es un aviso no bloqueante de [ESPERA_AVISO_MS]: la cámara sigue leyendo mientras se muestra.
 */
sealed interface EstadoEscaner {
    data object SinPermiso : EstadoEscaner
    data object Escaneando : EstadoEscaner
    data class Resolviendo(val codigo: String) : EstadoEscaner
    data class Exito(val proyecto: Proyecto) : EstadoEscaner
    data class YaGuardado(val proyecto: Proyecto) : EstadoEscaner
    data class Error(val mensaje: String) : EstadoEscaner
}

/** Sin dependencias de CameraX: la cámara solo entrega texto a [codigoDetectado]. */
class EscanerQrViewModel(
    private val catalogo: CatalogoRepository,
    private val feria: FeriaRepository,
    private val vinculacion: VinculacionRepository,
    private val reloj: () -> Long = System::currentTimeMillis
) : ViewModel() {

    private val _estado = MutableStateFlow<EstadoEscaner>(EstadoEscaner.SinPermiso)
    val estado: StateFlow<EstadoEscaner> = _estado.asStateFlow()

    private var tienePermiso = false
    private var ultimoContenido: String? = null
    private var ultimaLectura = 0L
    private var avisoJob: Job? = null

    /** La cámara solo analiza en estos estados (se pausa mientras se resuelve o se muestra un resultado). */
    val aceptaCodigos: Boolean
        get() = _estado.value.let { it is EstadoEscaner.Escaneando || it is EstadoEscaner.Error }

    /** Cada vez que se abre el escáner. */
    fun iniciar(permisoConcedido: Boolean) {
        avisoJob?.cancel()
        tienePermiso = permisoConcedido
        ultimoContenido = null
        _estado.value = estadoBase()
    }

    fun permisoCambiado(concedido: Boolean) {
        tienePermiso = concedido
        val actual = _estado.value
        if (!concedido && (actual is EstadoEscaner.Escaneando || actual is EstadoEscaner.Error)) {
            _estado.value = EstadoEscaner.SinPermiso
        } else if (concedido && actual is EstadoEscaner.SinPermiso) {
            _estado.value = EstadoEscaner.Escaneando
        }
    }

    /**
     * Contenido leído por la cámara. Devuelve true si se tomó en cuenta (para la vibración háptica).
     * Se ignora mientras se resuelve otro código y el mismo contenido dentro de [DEBOUNCE_MS].
     */
    fun codigoDetectado(contenido: String): Boolean {
        if (!aceptaCodigos) return false
        val ahora = reloj()
        if (contenido == ultimoContenido && ahora - ultimaLectura < DEBOUNCE_MS) return false
        ultimoContenido = contenido
        ultimaLectura = ahora
        val codigo = QrParser.parsear(contenido)
        if (codigo == null) {
            mostrarAviso(QrParser.MENSAJE_NO_RECONOCIDO)
        } else {
            resolver(codigo)
        }
        return true
    }

    /** Ingreso manual (sin cámara o sin permiso). Devuelve el error del campo, o null si se aceptó. */
    fun ingresarManual(texto: String): String? {
        val codigo = QrParser.parsear(texto) ?: return "${QrParser.MENSAJE_NO_RECONOCIDO}: usa el formato CIMUC-P-000"
        if (_estado.value is EstadoEscaner.Resolviendo) return "Espera: ya se está buscando un código"
        resolver(codigo)
        return null
    }

    /** "Seguir escaneando" o cerrar el diálogo del resultado: vuelve a leer, sin repetir el último código al tiro. */
    fun seguirEscaneando() {
        avisoJob?.cancel()
        ultimaLectura = reloj()
        _estado.value = estadoBase()
    }

    private fun resolver(codigo: String) {
        avisoJob?.cancel()
        _estado.value = EstadoEscaner.Resolviendo(codigo)
        viewModelScope.launch {
            when (val r = catalogo.buscarPorCodigoQr(codigo)) {
                is Resultado.Exito -> {
                    val agregado = feria.registrarEscaneo(r.datos) // Room: escaneo PENDIENTE_CREAR + favorito
                    vinculacion.sincronizarEnSegundoPlano()          // POST /escaneos y /favoritos (o queda pendiente)
                    _estado.value = if (agregado) EstadoEscaner.Exito(r.datos) else EstadoEscaner.YaGuardado(r.datos)
                }
                is Resultado.Error -> mostrarAviso(
                    when (r.error.tipo) {
                        TipoError.NO_ENCONTRADO -> "No hay ningún proyecto con el código $codigo"
                        TipoError.SIN_CONEXION -> "Sin conexión: no se pudo verificar $codigo"
                        else -> r.error.mensaje
                    }
                )
            }
        }
    }

    private fun mostrarAviso(mensaje: String) {
        avisoJob?.cancel()
        _estado.value = EstadoEscaner.Error(mensaje)
        avisoJob = viewModelScope.launch {
            delay(ESPERA_AVISO_MS)
            if (_estado.value is EstadoEscaner.Error) _estado.value = estadoBase()
        }
    }

    private fun estadoBase(): EstadoEscaner = if (tienePermiso) EstadoEscaner.Escaneando else EstadoEscaner.SinPermiso

    companion object {
        const val ESPERA_AVISO_MS = 2_000L
        const val DEBOUNCE_MS = 2_500L
    }
}
