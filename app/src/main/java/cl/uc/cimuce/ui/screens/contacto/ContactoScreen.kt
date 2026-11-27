package cl.uc.cimuce.ui.screens.contacto

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.uc.cimuce.data.model.DatosSolicitud
import cl.uc.cimuce.data.model.EstadoSolicitud
import cl.uc.cimuce.data.model.PerfilUsuario
import cl.uc.cimuce.data.model.Proyecto
import cl.uc.cimuce.data.model.Solicitud
import cl.uc.cimuce.data.seed.SeedLocal
import cl.uc.cimuce.ui.AppViewModelProvider
import cl.uc.cimuce.ui.UiState
import cl.uc.cimuce.ui.components.DialogExito
import cl.uc.cimuce.ui.components.EncabezadoPestana
import cl.uc.cimuce.ui.components.EtiquetaSeccion
import cl.uc.cimuce.ui.components.ListaCargando
import cl.uc.cimuce.ui.components.TarjetaRecienteHorizontal
import cl.uc.cimuce.ui.components.TarjetaSolicitud
import cl.uc.cimuce.ui.screens.solicitud.AperturaFormulario
import cl.uc.cimuce.ui.screens.solicitud.FormularioSolicitudSheet
import cl.uc.cimuce.ui.screens.solicitud.ResultadoFormulario
import cl.uc.cimuce.ui.theme.Blanco
import cl.uc.cimuce.ui.theme.BordeSuave
import cl.uc.cimuce.ui.theme.CIMUCETheme
import cl.uc.cimuce.ui.theme.Caramelo
import cl.uc.cimuce.ui.theme.Crema
import cl.uc.cimuce.ui.theme.Etiqueta
import cl.uc.cimuce.ui.theme.Link
import cl.uc.cimuce.ui.theme.SansCuerpo
import cl.uc.cimuce.ui.theme.SerifTitulos
import cl.uc.cimuce.ui.theme.TextoCuerpo
import cl.uc.cimuce.ui.theme.TextoSecundario
import cl.uc.cimuce.ui.theme.TextoSobreVerde
import cl.uc.cimuce.ui.theme.VerdeOscuro
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactoScreen(
    perfilOnboarding: PerfilUsuario?,
    guardados: List<Proyecto>,
    onQuitarFavorito: (Int) -> Unit,
    onAbrirDetalle: (Int) -> Unit,
    onCambiarPerfil: () -> Unit,
    viewModel: ContactoViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val solicitudes by viewModel.solicitudes.collectAsStateWithLifecycle()
    val refrescando by viewModel.refrescando.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var apertura by rememberSaveable { mutableStateOf<AperturaFormulario?>(null) }
    var resultado by rememberSaveable { mutableStateOf<ResultadoFormulario?>(null) }
    var porEliminar by rememberSaveable { mutableStateOf<Long?>(null) }

    // Cada vez que se entra a Contacto se traen los cambios del servidor (p. ej. estados desde Postman).
    LaunchedEffect(Unit) { viewModel.alEntrar() }
    LaunchedEffect(Unit) { viewModel.avisos.collect { snackbar.showSnackbar(it, duration = SnackbarDuration.Long) } }

    Box(Modifier.fillMaxSize()) {
        PullToRefreshBox(isRefreshing = refrescando, onRefresh = viewModel::refrescar, modifier = Modifier.fillMaxSize()) {
            ContactoContenido(
                solicitudes = (solicitudes as? UiState.Exito)?.datos.orEmpty(),
                cargandoSolicitudes = solicitudes is UiState.Cargando,
                guardados = guardados,
                perfilActual = perfilOnboarding,
                onNuevaSolicitud = { apertura = AperturaFormulario() },
                onEditar = { apertura = AperturaFormulario(localIdEdicion = it) },
                onEliminar = { porEliminar = it },
                onQuitarFavorito = onQuitarFavorito,
                onAbrirDetalle = onAbrirDetalle,
                onCambiarPerfil = onCambiarPerfil
            )
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp)) { datos ->
            // "Deshacer" en caramelo (el acento de la app) en vez del morado por defecto de Material.
            Snackbar(datos, actionColor = Caramelo)
        }
    }

    apertura?.let { a ->
        FormularioSolicitudSheet(
            apertura = a,
            onCerrar = { apertura = null },
            onTerminado = {
                apertura = null
                resultado = it
            }
        )
    }
    resultado?.let { DialogExito(titulo = it.titulo, mensaje = it.mensaje, onCerrar = { resultado = null }) }

    porEliminar?.let { localId ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            containerColor = Blanco,
            title = { Text("¿Eliminar solicitud?", fontFamily = SerifTitulos, fontWeight = FontWeight.Bold) },
            text = { Text("También se eliminará del servidor del CIM UC.", fontFamily = SansCuerpo) },
            confirmButton = {
                TextButton(onClick = {
                    porEliminar = null
                    viewModel.eliminarConDeshacer(localId)
                    scope.launch {
                        // Indefinite + timeout: el "Deshacer" dura exactamente lo que espera el ViewModel (5 s).
                        val accion = withTimeoutOrNull(ContactoViewModel.ESPERA_DESHACER_MS) {
                            snackbar.showSnackbar("Solicitud eliminada", actionLabel = "Deshacer", duration = SnackbarDuration.Indefinite)
                        }
                        if (accion == SnackbarResult.ActionPerformed) viewModel.deshacer(localId)
                    }
                }) { Text("Eliminar", fontFamily = SansCuerpo, fontWeight = FontWeight.SemiBold, color = Link) }
            },
            dismissButton = {
                TextButton(onClick = { porEliminar = null }) {
                    Text("Cancelar", fontFamily = SansCuerpo, color = TextoSecundario)
                }
            }
        )
    }
}

@Composable
fun ContactoContenido(
    solicitudes: List<SolicitudItem>,
    cargandoSolicitudes: Boolean,
    guardados: List<Proyecto>,
    perfilActual: PerfilUsuario?,
    onNuevaSolicitud: () -> Unit,
    onEditar: (Long) -> Unit,
    onEliminar: (Long) -> Unit,
    onQuitarFavorito: (Int) -> Unit,
    onAbrirDetalle: (Int) -> Unit,
    onCambiarPerfil: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Crema).statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item { EncabezadoPestana("Contacto", "Conecta con el Centro UC de Innovación en Madera") }
        item { TarjetaDatosContacto() }
        item { FilaPerfil(perfilActual, onCambiarPerfil) }
        item { TarjetaNuevaSolicitud(onNuevaSolicitud) }

        item { EtiquetaSeccion("Mis solicitudes", Modifier.padding(top = 8.dp)) }
        when {
            cargandoSolicitudes -> item { ListaCargando(cantidad = 2) }
            solicitudes.isEmpty() -> item { TextoVacio("Aún no has enviado solicitudes") }
            else -> items(solicitudes, key = { "solicitud-${it.solicitud.localId}" }) { item ->
                TarjetaSolicitud(
                    solicitud = item.solicitud,
                    tituloProyecto = item.tituloProyecto,
                    onEditar = { onEditar(item.solicitud.localId) },
                    onEliminar = { onEliminar(item.solicitud.localId) },
                    modifier = Modifier.animateItem()
                )
            }
        }

        item { EtiquetaSeccion("Mis guardados", Modifier.padding(top = 8.dp)) }
        if (guardados.isEmpty()) {
            item { TextoVacio("Guarda proyectos con ♡ o con el Modo Feria") }
        } else {
            items(guardados, key = { "guardado-${it.idProyecto}" }) { p ->
                TarjetaRecienteHorizontal(
                    proyecto = p,
                    onClick = { onAbrirDetalle(p.idProyecto) },
                    modifier = Modifier.animateItem(),
                    accion = {
                        IconButton(onClick = { onQuitarFavorito(p.idProyecto) }) {
                            Icon(Icons.Filled.BookmarkRemove, contentDescription = "Quitar de guardados", tint = Etiqueta)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun TextoVacio(texto: String) {
    Text(text = texto, fontFamily = SansCuerpo, fontSize = 14.sp, color = TextoSecundario)
}

/** Reemplaza al formulario en línea: mismo estilo de tarjeta, el formulario se abre en un bottom sheet. */
@Composable
private fun TarjetaNuevaSolicitud(onNuevaSolicitud: () -> Unit) {
    val forma = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Blanco, forma)
            .border(1.dp, BordeSuave, forma)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Envíanos tu solicitud", fontFamily = SerifTitulos, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = TextoCuerpo)
        Text(
            "Cuéntanos qué necesitas; puedes asociarla a un proyecto y seguir su estado aquí.",
            fontFamily = SansCuerpo,
            fontSize = 14.sp,
            color = TextoSecundario
        )
        Button(
            onClick = onNuevaSolicitud,
            modifier = Modifier.fillMaxWidth().height(52.dp).padding(top = 4.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Caramelo, contentColor = Color.White)
        ) {
            Text("Nueva solicitud", fontFamily = SansCuerpo, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

/** Perfil del Matchmaking guardado en el dispositivo y acceso para volver al onboarding. */
@Composable
private fun FilaPerfil(perfil: PerfilUsuario?, onCambiarPerfil: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = perfil?.let { "Tu perfil: ${it.etiqueta}" } ?: "Sin perfil elegido",
            fontFamily = SansCuerpo,
            fontSize = 14.sp,
            color = TextoSecundario,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onCambiarPerfil) {
            Text("Cambiar perfil", fontFamily = SansCuerpo, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Link)
        }
    }
}

/** Datos ficticios del centro, con el estilo de la tarjeta CTA. */
@Composable
private fun TarjetaDatosContacto() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(VerdeOscuro, RoundedCornerShape(20.dp))
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Centro UC de Innovación en Madera",
            fontFamily = SerifTitulos,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = Color.White
        )
        FilaDato(Icons.Filled.Email, "contacto@ejemplo-cimuc.cl")
        FilaDato(Icons.Filled.Phone, "+56 2 0000 0000")
        FilaDato(Icons.Filled.LocationOn, "Campus San Joaquín (referencial)")
    }
}

@Composable
private fun FilaDato(icono: ImageVector, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icono, contentDescription = null, tint = Caramelo, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(texto, fontFamily = SansCuerpo, fontSize = 15.sp, color = TextoSobreVerde)
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 1700)
@Composable
private fun ContactoPreview() {
    val datos = DatosSolicitud(
        "Camila Fuentes", "Constructora Ñuble Sur", "camila@ejemplo.cl", PerfilUsuario.EMPRESA,
        "Nos interesa conocer los ensayos de uniones mecánicas para CLT.", 1
    )
    CIMUCETheme {
        ContactoContenido(
            solicitudes = listOf(
                SolicitudItem(Solicitud(1, 1, datos, EstadoSolicitud.EN_REVISION, 1_764_200_000_000, false), SeedLocal.getPorId(1)!!.titulo),
                SolicitudItem(Solicitud(2, null, datos.copy(idProyecto = null), EstadoSolicitud.PENDIENTE, 1_764_300_000_000, true), null)
            ),
            cargandoSolicitudes = false,
            guardados = listOf(SeedLocal.getPorId(1)!!, SeedLocal.getPorId(21)!!),
            perfilActual = PerfilUsuario.ACADEMIA,
            onNuevaSolicitud = {}, onEditar = {}, onEliminar = {}, onQuitarFavorito = {}, onAbrirDetalle = {}, onCambiarPerfil = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 900)
@Composable
private fun ContactoVacioPreview() {
    CIMUCETheme {
        ContactoContenido(
            solicitudes = emptyList(), cargandoSolicitudes = false, guardados = emptyList(), perfilActual = null,
            onNuevaSolicitud = {}, onEditar = {}, onEliminar = {}, onQuitarFavorito = {}, onAbrirDetalle = {}, onCambiarPerfil = {}
        )
    }
}
