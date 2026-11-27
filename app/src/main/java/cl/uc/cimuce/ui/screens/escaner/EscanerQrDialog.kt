package cl.uc.cimuce.ui.screens.escaner

import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.NoPhotography
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.uc.cimuce.ui.AppViewModelProvider
import cl.uc.cimuce.ui.components.DialogExito
import cl.uc.cimuce.ui.screens.escaner.camara.VistaCamaraQr
import cl.uc.cimuce.ui.screens.inicio.EncabezadoModoFeria
import cl.uc.cimuce.ui.screens.inicio.MarcoEscaner
import cl.uc.cimuce.ui.theme.Blanco
import cl.uc.cimuce.ui.theme.CIMUCETheme
import cl.uc.cimuce.ui.theme.Caramelo
import cl.uc.cimuce.ui.theme.SansCuerpo
import cl.uc.cimuce.ui.theme.SerifTitulos

private val FondoEscaner = Color(0xFF0F1A13)
private val VeloEscaner = Color(0x990F1A13)

/**
 * Escáner QR real del Modo Feria en un Dialog a pantalla completa (no suma niveles de navegación, NF2).
 * Mantiene el estilo del Modo Feria: recuadro de 240dp con esquinas caramelo y línea animada.
 */
@Composable
fun EscanerQrDialog(
    onCerrar: () -> Unit,
    onVerProyecto: (Int) -> Unit,
    viewModel: EscanerQrViewModel = viewModel(key = "escaner-qr", factory = AppViewModelProvider.Factory)
) {
    val contexto = LocalContext.current
    val haptico = LocalHapticFeedback.current
    var permiso by remember { mutableStateOf(tienePermisoCamara(contexto)) }
    var negadoPermanente by rememberSaveable { mutableStateOf(false) }
    var iniciado by rememberSaveable { mutableStateOf(false) }
    var linternaDisponible by remember { mutableStateOf(false) }
    var linterna by rememberSaveable { mutableStateOf(false) }
    var errorCamara by remember { mutableStateOf<String?>(null) }
    var ingresoManual by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!iniciado) {
            viewModel.iniciar(permiso)
            iniciado = true
        }
    }
    // Al volver de Ajustes (o si se revoca con adb) se vuelve a consultar el permiso.
    LifecycleResumeEffect(Unit) {
        val ahora = tienePermisoCamara(contexto)
        if (ahora != permiso) {
            permiso = ahora
            viewModel.permisoCambiado(ahora)
        }
        onPauseOrDispose { }
    }
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        permiso = concedido
        viewModel.permisoCambiado(concedido)
        // Sin "rationale" tras una negativa = "No volver a preguntar": solo queda Ajustes.
        negadoPermanente = !concedido && contexto.buscarActividad()?.let {
            !ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.CAMERA)
        } == true
    }

    val estado by viewModel.estado.collectAsStateWithLifecycle()

    Dialog(
        onDismissRequest = onCerrar,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(Modifier.fillMaxSize().background(FondoEscaner)) {
            if (permiso && errorCamara == null) {
                VistaCamaraQr(
                    analizar = estado is EstadoEscaner.Escaneando || estado is EstadoEscaner.Error,
                    linternaEncendida = linterna,
                    onCodigo = { if (viewModel.codigoDetectado(it)) haptico.performHapticFeedback(HapticFeedbackType.LongPress) },
                    onLinternaDisponible = { linternaDisponible = it },
                    onErrorCamara = { errorCamara = it },
                    modifier = Modifier.fillMaxSize()
                )
                CapaEscaneo(estado)
            } else {
                PantallaSinCamara(
                    mensajeError = errorCamara,
                    negadoPermanente = negadoPermanente,
                    onPermitir = { pedirPermiso.launch(Manifest.permission.CAMERA) },
                    onAbrirAjustes = { contexto.abrirAjustesDeLaApp() }
                )
            }

            BarraSuperior(
                mostrarLinterna = permiso && linternaDisponible && errorCamara == null,
                linterna = linterna,
                onLinterna = { linterna = !linterna },
                onCerrar = onCerrar
            )
            Column(
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                (estado as? EstadoEscaner.Error)?.let { AvisoEscaner(it.mensaje) }
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = { ingresoManual = true }) {
                    Icon(Icons.Filled.Keyboard, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text("Ingresar código manualmente", fontFamily = SansCuerpo, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }
        }

        if (ingresoManual) {
            DialogoIngresoManual(
                validar = viewModel::ingresarManual,
                onCerrar = { ingresoManual = false }
            )
        }
        when (val e = estado) {
            is EstadoEscaner.Exito -> DialogExito(
                titulo = "¡Proyecto guardado!",
                mensaje = "${e.proyecto.titulo} se agregó a Mis guardados",
                onCerrar = { onVerProyecto(e.proyecto.idProyecto) },
                textoBoton = "Ver proyecto",
                textoSecundario = "Seguir escaneando",
                onSecundario = viewModel::seguirEscaneando
            )
            is EstadoEscaner.YaGuardado -> DialogExito(
                titulo = e.proyecto.titulo,
                mensaje = "Ya tenías este proyecto en Mis guardados",
                onCerrar = { onVerProyecto(e.proyecto.idProyecto) },
                textoBoton = "Ver proyecto",
                textoSecundario = "Seguir escaneando",
                onSecundario = viewModel::seguirEscaneando
            )
            else -> Unit
        }
    }
}

/** Overlay del Modo Feria sobre la cámara: mismo encabezado, recuadro y línea animada. */
@Composable
private fun CapaEscaneo(estado: EstadoEscaner) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Column(
            Modifier.background(VeloEscaner, RoundedCornerShape(16.dp)).padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) { EncabezadoModoFeria() }
        Spacer(Modifier.height(28.dp))
        MarcoEscaner()
        Spacer(Modifier.height(24.dp))
        if (estado is EstadoEscaner.Resolviendo) {
            Row(
                Modifier.background(VeloEscaner, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(color = Caramelo, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("Buscando ${estado.codigo}…", fontFamily = SansCuerpo, fontSize = 15.sp, color = Color.White)
            }
        }
    }
}

@Composable
private fun BarraSuperior(mostrarLinterna: Boolean, linterna: Boolean, onLinterna: () -> Unit, onCerrar: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onCerrar) { Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = Color.White) }
        Spacer(Modifier.weight(1f))
        if (mostrarLinterna) {
            IconButton(onClick = onLinterna) {
                Icon(
                    if (linterna) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                    contentDescription = if (linterna) "Apagar linterna" else "Encender linterna",
                    tint = if (linterna) Caramelo else Color.White
                )
            }
        }
    }
}

/** Aviso no bloqueante (estilo snackbar) sobre la cámara. */
@Composable
private fun AvisoEscaner(mensaje: String) {
    Text(
        text = mensaje,
        fontFamily = SansCuerpo,
        fontSize = 14.sp,
        color = Color.White,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .padding(horizontal = 24.dp)
            .background(Color(0xFF2B2118), RoundedCornerShape(10.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    )
}

/** Sin permiso (con la explicación previa) o sin cámara: siempre queda el ingreso manual. */
@Composable
private fun PantallaSinCamara(
    mensajeError: String?,
    negadoPermanente: Boolean,
    onPermitir: () -> Unit,
    onAbrirAjustes: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        EncabezadoModoFeria()
        Spacer(Modifier.height(32.dp))
        Icon(
            if (mensajeError != null) Icons.Filled.NoPhotography else Icons.Filled.PhotoCamera,
            contentDescription = null,
            tint = Caramelo,
            modifier = Modifier.size(56.dp)
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = mensajeError ?: "Usamos la cámara solo para leer códigos QR del stand",
            fontFamily = SerifTitulos,
            fontWeight = FontWeight.Bold,
            fontSize = 21.sp,
            lineHeight = 27.sp,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        if (mensajeError == null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (negadoPermanente) "El permiso de cámara está bloqueado. Puedes activarlo en los ajustes de la app."
                else "No guardamos fotos ni video.",
                fontFamily = SansCuerpo,
                fontSize = 15.sp,
                color = Color.White.copy(alpha = 0.75f),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = if (negadoPermanente) onAbrirAjustes else onPermitir,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Caramelo, contentColor = Color.White),
                modifier = Modifier.height(48.dp)
            ) {
                Text(
                    if (negadoPermanente) "Abrir ajustes" else "Permitir cámara",
                    fontFamily = SansCuerpo,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun DialogoIngresoManual(validar: (String) -> String?, onCerrar: () -> Unit) {
    // Prefijo ya escrito y el cursor al final: basta con escribir los 3 dígitos.
    var texto by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue("CIMUC-P-", selection = TextRange("CIMUC-P-".length)))
    }
    var error by remember { mutableStateOf<String?>(null) }
    val foco = remember { FocusRequester() }
    LaunchedEffect(Unit) { foco.requestFocus() }
    val buscar = {
        error = validar(texto.text)
        if (error == null) onCerrar()
    }
    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = Blanco,
        title = { Text("Ingresar código", fontFamily = SerifTitulos, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = texto,
                onValueChange = {
                    texto = it
                    error = null
                },
                label = { Text("Código del stand", fontFamily = SansCuerpo) },
                placeholder = { Text("CIMUC-P-001", fontFamily = SansCuerpo) },
                singleLine = true,
                isError = error != null,
                supportingText = { Text(error ?: "Está impreso bajo el QR del stand", fontFamily = SansCuerpo) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { buscar() }),
                modifier = Modifier.fillMaxWidth().focusRequester(foco)
            )
        },
        confirmButton = {
            TextButton(onClick = buscar) { Text("Buscar", fontFamily = SansCuerpo, fontWeight = FontWeight.SemiBold, color = Caramelo) }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Cancelar", fontFamily = SansCuerpo, color = Color.Gray) }
        }
    )
}

private fun tienePermisoCamara(contexto: Context) =
    ContextCompat.checkSelfPermission(contexto, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

private fun Context.buscarActividad(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

private fun Context.abrirAjustesDeLaApp() {
    startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760, backgroundColor = 0xFF0F1A13)
@Composable
private fun EscaneoPreview() {
    CIMUCETheme { Box(Modifier.fillMaxSize().background(FondoEscaner)) { CapaEscaneo(EstadoEscaner.Resolviendo("CIMUC-P-004")) } }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760, backgroundColor = 0xFF0F1A13)
@Composable
private fun SinPermisoPreview() {
    CIMUCETheme {
        Box(Modifier.fillMaxSize().background(FondoEscaner)) {
            PantallaSinCamara(mensajeError = null, negadoPermanente = true, onPermitir = {}, onAbrirAjustes = {})
            Column(Modifier.align(Alignment.BottomCenter).padding(24.dp)) { AvisoEscaner("No hay ningún proyecto con el código CIMUC-P-099") }
        }
    }
}
