package cl.uc.cimuce.ui.screens.solicitud

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.uc.cimuce.data.model.PerfilUsuario
import cl.uc.cimuce.data.model.Proyecto
import cl.uc.cimuce.data.seed.SeedLocal
import cl.uc.cimuce.data.util.normalizarTexto
import cl.uc.cimuce.ui.AppViewModelProvider
import cl.uc.cimuce.ui.theme.Blanco
import cl.uc.cimuce.ui.theme.BordeChip
import cl.uc.cimuce.ui.theme.CIMUCETheme
import cl.uc.cimuce.ui.theme.Caramelo
import cl.uc.cimuce.ui.theme.Crema
import cl.uc.cimuce.ui.theme.SansCuerpo
import cl.uc.cimuce.ui.theme.SerifTitulos
import cl.uc.cimuce.ui.theme.TextoCuerpo
import cl.uc.cimuce.ui.theme.TextoError
import cl.uc.cimuce.ui.theme.TextoSecundario
import cl.uc.cimuce.ui.theme.VerdeOscuro

/**
 * Formulario de solicitud en un ModalBottomSheet (no agrega niveles de navegación, NF2).
 * Lo usan Detalle, el sheet de un integrante y Contacto; también sirve para editar.
 * onTerminado recibe lo que debe mostrar el DialogExito (el sheet ya se debe cerrar).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularioSolicitudSheet(
    apertura: AperturaFormulario,
    onCerrar: () -> Unit,
    onTerminado: (ResultadoFormulario) -> Unit,
    viewModel: FormularioSolicitudViewModel = viewModel(key = "formulario-solicitud", factory = AppViewModelProvider.Factory)
) {
    // Se reinicia en cada apertura; sobrevive a la rotación (rememberSaveable).
    var iniciado by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!iniciado) {
            viewModel.iniciar(apertura)
            iniciado = true
        }
    }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val proyectos by viewModel.proyectos.collectAsStateWithLifecycle()

    val resultado = estado.resultado
    LaunchedEffect(resultado) {
        if (resultado != null) {
            viewModel.consumirResultado()
            onTerminado(resultado)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = Crema
    ) {
        ContenidoFormularioSolicitud(
            estado = estado,
            proyectos = proyectos,
            onNombre = viewModel::cambiarNombre,
            onOrganizacion = viewModel::cambiarOrganizacion,
            onEmail = viewModel::cambiarEmail,
            onPerfil = viewModel::cambiarPerfil,
            onProyecto = viewModel::cambiarProyecto,
            onMensaje = viewModel::cambiarMensaje,
            onPerderFoco = viewModel::perderFoco,
            onEnviar = viewModel::enviar
        )
    }
}

@Composable
fun ContenidoFormularioSolicitud(
    estado: EstadoFormulario,
    proyectos: List<Proyecto>,
    onNombre: (String) -> Unit,
    onOrganizacion: (String) -> Unit,
    onEmail: (String) -> Unit,
    onPerfil: (PerfilUsuario) -> Unit,
    onProyecto: (Int?) -> Unit,
    onMensaje: (String) -> Unit,
    onPerderFoco: (CampoSolicitud) -> Unit,
    onEnviar: () -> Unit
) {
    val c = estado.campos
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(estado.titulo, fontFamily = SerifTitulos, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = TextoCuerpo)
        Text(
            "Te responderemos al email que indiques",
            fontFamily = SansCuerpo,
            fontSize = 14.sp,
            color = TextoSecundario
        )
        estado.mensajeGeneral?.let { AvisoError(it) }

        CampoFormulario("Nombre", c.nombre, onNombre, estado.errorDe(CampoSolicitud.NOMBRE)) { onPerderFoco(CampoSolicitud.NOMBRE) }
        CampoFormulario("Organización", c.organizacion, onOrganizacion, estado.errorDe(CampoSolicitud.ORGANIZACION)) {
            onPerderFoco(CampoSolicitud.ORGANIZACION)
        }
        CampoFormulario(
            etiqueta = "Email",
            valor = c.email,
            onCambio = onEmail,
            error = estado.errorDe(CampoSolicitud.EMAIL),
            teclado = KeyboardType.Email,
            onPerderFoco = { onPerderFoco(CampoSolicitud.EMAIL) }
        )
        SelectorPerfil(c.perfil, onPerfil, estado.errorDe(CampoSolicitud.PERFIL))
        SelectorProyecto(proyectos, c.idProyecto, onProyecto, estado.errorDe(CampoSolicitud.PROYECTO))
        CampoFormulario(
            etiqueta = "Mensaje",
            valor = c.mensaje,
            onCambio = onMensaje,
            error = estado.errorDe(CampoSolicitud.MENSAJE),
            multilinea = true,
            contador = "${c.mensaje.trim().length}/${ValidadorSolicitud.MENSAJE_MAX}",
            onPerderFoco = { onPerderFoco(CampoSolicitud.MENSAJE) }
        )
        Button(
            onClick = onEnviar,
            enabled = !estado.enviando,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Caramelo,
                contentColor = Color.White,
                disabledContainerColor = Caramelo.copy(alpha = 0.7f),
                disabledContentColor = Color.White
            )
        ) {
            if (estado.enviando) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("Enviando…", fontFamily = SansCuerpo, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            } else {
                Text(estado.textoBoton, fontFamily = SansCuerpo, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun AvisoError(mensaje: String) {
    val forma = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Blanco, forma)
            .border(1.dp, TextoError.copy(alpha = 0.4f), forma)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = TextoError, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(mensaje, fontFamily = SansCuerpo, fontSize = 14.sp, color = TextoError)
    }
}

private val EstiloCampo = TextStyle(fontFamily = SansCuerpo, fontSize = 15.sp, color = TextoCuerpo)

@Composable
private fun coloresCampo() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = VerdeOscuro,
    unfocusedBorderColor = BordeChip,
    focusedLabelColor = VerdeOscuro,
    unfocusedLabelColor = TextoSecundario,
    cursorColor = VerdeOscuro,
    focusedContainerColor = Blanco,
    unfocusedContainerColor = Blanco,
    errorContainerColor = Blanco
)

/** Campo con error bajo el texto; avisa cuando pierde el foco (después de haberlo tenido). */
@Composable
private fun CampoFormulario(
    etiqueta: String,
    valor: String,
    onCambio: (String) -> Unit,
    error: String?,
    multilinea: Boolean = false,
    teclado: KeyboardType = KeyboardType.Text,
    contador: String? = null,
    onPerderFoco: () -> Unit
) {
    var tuvoFoco by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta, fontFamily = SansCuerpo) },
        isError = error != null,
        supportingText = when {
            error != null -> {
                { Text(error, fontFamily = SansCuerpo, modifier = Modifier.semantics { this.error(error) }) }
            }
            contador != null -> {
                { Text(contador, fontFamily = SansCuerpo, modifier = Modifier.fillMaxWidth(), color = TextoSecundario) }
            }
            else -> null
        },
        singleLine = !multilinea,
        minLines = if (multilinea) 4 else 1,
        textStyle = EstiloCampo,
        shape = RoundedCornerShape(12.dp),
        colors = coloresCampo(),
        keyboardOptions = KeyboardOptions(
            capitalization = if (teclado == KeyboardType.Email) KeyboardCapitalization.None else KeyboardCapitalization.Sentences,
            keyboardType = teclado,
            imeAction = if (multilinea) ImeAction.Default else ImeAction.Next
        ),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (multilinea) Modifier.heightIn(min = 120.dp) else Modifier)
            .onFocusChanged {
                if (tuvoFoco && !it.isFocused) onPerderFoco()
                tuvoFoco = it.isFocused
            }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorPerfil(perfil: PerfilUsuario?, onPerfil: (PerfilUsuario) -> Unit, error: String?) {
    var abierto by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = it }) {
        OutlinedTextField(
            value = perfil?.etiqueta.orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text("Perfil", fontFamily = SansCuerpo) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto) },
            isError = error != null,
            supportingText = error?.let { { Text(it, fontFamily = SansCuerpo) } },
            textStyle = EstiloCampo,
            shape = RoundedCornerShape(12.dp),
            colors = coloresCampo(),
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }, containerColor = Blanco) {
            PerfilUsuario.entries.forEach { opcion ->
                DropdownMenuItem(
                    text = { Text(opcion.etiqueta, fontFamily = SansCuerpo) },
                    onClick = {
                        onPerfil(opcion)
                        abierto = false
                    }
                )
            }
        }
    }
}

/** "Proyecto relacionado" opcional: se escribe para filtrar (sin tildes) y se elige de la lista. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorProyecto(
    proyectos: List<Proyecto>,
    idSeleccionado: Int?,
    onProyecto: (Int?) -> Unit,
    error: String?
) {
    val seleccionado = proyectos.find { it.idProyecto == idSeleccionado }
    var abierto by remember { mutableStateOf(false) }
    var busqueda by remember(idSeleccionado, seleccionado?.titulo) { mutableStateOf(seleccionado?.titulo.orEmpty()) }
    val consulta = normalizarTexto(busqueda)
    val opciones = if (seleccionado != null && busqueda == seleccionado.titulo) proyectos
    else proyectos.filter { normalizarTexto(it.titulo).contains(consulta) }

    ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = it }) {
        OutlinedTextField(
            value = busqueda,
            onValueChange = {
                busqueda = it
                abierto = true
                if (seleccionado != null && it != seleccionado.titulo) onProyecto(null)
            },
            label = { Text("Proyecto relacionado (opcional)", fontFamily = SansCuerpo) },
            placeholder = { Text("Buscar por título…", fontFamily = SansCuerpo) },
            singleLine = true,
            trailingIcon = {
                if (busqueda.isNotEmpty()) {
                    IconButton(onClick = {
                        busqueda = ""
                        onProyecto(null)
                    }) { Icon(Icons.Filled.Close, contentDescription = "Quitar proyecto") }
                } else {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto)
                }
            },
            isError = error != null,
            supportingText = error?.let { { Text(it, fontFamily = SansCuerpo) } },
            textStyle = EstiloCampo,
            shape = RoundedCornerShape(12.dp),
            colors = coloresCampo(),
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
        )
        ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }, containerColor = Blanco) {
            DropdownMenuItem(
                text = { Text("Sin proyecto (consulta general)", fontFamily = SansCuerpo, color = TextoSecundario) },
                onClick = {
                    busqueda = ""
                    onProyecto(null)
                    abierto = false
                }
            )
            opciones.take(MAX_OPCIONES).forEach { p ->
                DropdownMenuItem(
                    text = { Text(p.titulo, fontFamily = SansCuerpo, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                    onClick = {
                        busqueda = p.titulo
                        onProyecto(p.idProyecto)
                        abierto = false
                    }
                )
            }
            if (opciones.isEmpty()) {
                DropdownMenuItem(text = { Text("Sin coincidencias", fontFamily = SansCuerpo, color = TextoSecundario) }, onClick = {}, enabled = false)
            }
        }
    }
}

private const val MAX_OPCIONES = 8

@Preview(showBackground = true, widthDp = 360, heightDp = 1100, backgroundColor = 0xFFF8F4EE)
@Composable
private fun FormularioSolicitudPreview() {
    CIMUCETheme {
        ContenidoFormularioSolicitud(
            estado = EstadoFormulario(
                campos = CamposSolicitud(nombre = "C", email = "camila@", perfil = PerfilUsuario.EMPRESA, idProyecto = 1, mensaje = "Hola"),
                intentoEnviar = true,
                mensajeGeneral = "La solicitud tiene campos inválidos"
            ),
            proyectos = SeedLocal.getTodos(),
            onNombre = {}, onOrganizacion = {}, onEmail = {}, onPerfil = {}, onProyecto = {}, onMensaje = {},
            onPerderFoco = {}, onEnviar = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 1000, backgroundColor = 0xFFF8F4EE)
@Composable
private fun FormularioEnviandoPreview() {
    CIMUCETheme {
        ContenidoFormularioSolicitud(
            estado = EstadoFormulario(
                campos = CamposSolicitud("Camila Fuentes", "Constructora Ñuble Sur", "camila@ejemplo.cl", PerfilUsuario.EMPRESA, null, "Nos interesa conocer los ensayos."),
                enviando = true
            ),
            proyectos = emptyList(),
            onNombre = {}, onOrganizacion = {}, onEmail = {}, onPerfil = {}, onProyecto = {}, onMensaje = {},
            onPerderFoco = {}, onEnviar = {}
        )
    }
}
