package cl.uc.cimuce.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.uc.cimuce.data.model.DatosSolicitud
import cl.uc.cimuce.data.model.EstadoSolicitud
import cl.uc.cimuce.data.model.PerfilUsuario
import cl.uc.cimuce.data.model.Solicitud
import cl.uc.cimuce.ui.theme.Blanco
import cl.uc.cimuce.ui.theme.BordeSuave
import cl.uc.cimuce.ui.theme.CIMUCETheme
import cl.uc.cimuce.ui.theme.ChipAmbarFondo
import cl.uc.cimuce.ui.theme.ChipAmbarTexto
import cl.uc.cimuce.ui.theme.ChipAzulFondo
import cl.uc.cimuce.ui.theme.ChipAzulTexto
import cl.uc.cimuce.ui.theme.ChipVerdeFondo
import cl.uc.cimuce.ui.theme.ChipVerdeTexto
import cl.uc.cimuce.ui.theme.Etiqueta
import cl.uc.cimuce.ui.theme.Link
import cl.uc.cimuce.ui.theme.SansCuerpo
import cl.uc.cimuce.ui.theme.SerifTitulos
import cl.uc.cimuce.ui.theme.TextoChip
import cl.uc.cimuce.ui.theme.TextoCuerpo
import cl.uc.cimuce.ui.theme.TextoError
import cl.uc.cimuce.ui.theme.TextoSecundario
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FormatoFecha: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es-CL")).withZone(ZoneId.systemDefault())

fun formatearFecha(epochMillis: Long): String = FormatoFecha.format(Instant.ofEpochMilli(epochMillis))

/** Chip de estado de una solicitud: PENDIENTE ámbar, EN_REVISION azul suave, RESPONDIDA verde. */
@Composable
fun ChipEstadoSolicitud(estado: EstadoSolicitud, modifier: Modifier = Modifier) {
    val (fondo, texto) = when (estado) {
        EstadoSolicitud.PENDIENTE -> ChipAmbarFondo to ChipAmbarTexto
        EstadoSolicitud.EN_REVISION -> ChipAzulFondo to ChipAzulTexto
        EstadoSolicitud.RESPONDIDA -> ChipVerdeFondo to ChipVerdeTexto
    }
    Text(
        text = estado.etiqueta,
        color = texto,
        fontFamily = SansCuerpo,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        modifier = modifier
            .background(fondo, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

/**
 * Tarjeta de "Mis solicitudes": proyecto (si tiene), extracto, fecha, estado y si está sincronizada.
 * Editar se ve deshabilitado si la solicitud está RESPONDIDA y al tocarlo explica por qué (tooltip).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TarjetaSolicitud(
    solicitud: Solicitud,
    tituloProyecto: String?,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val forma = RoundedCornerShape(16.dp)
    val scope = rememberCoroutineScope()
    val tooltip = rememberTooltipState()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Blanco, forma)
            .border(1.dp, BordeSuave, forma)
            .padding(start = 16.dp, end = 4.dp, top = 14.dp, bottom = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 12.dp)) {
            ChipEstadoSolicitud(solicitud.estado)
            Spacer(Modifier.weight(1f))
            when {
                solicitud.errorSync != null ->
                    Icon(Icons.Filled.ErrorOutline, contentDescription = "No se pudo enviar", tint = TextoError, modifier = Modifier.size(20.dp))
                solicitud.pendienteSync ->
                    Icon(Icons.Filled.CloudOff, contentDescription = "Pendiente de sincronizar", tint = Etiqueta, modifier = Modifier.size(20.dp))
                else ->
                    Icon(Icons.Filled.CloudDone, contentDescription = "Sincronizada", tint = ChipVerdeTexto, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = tituloProyecto ?: "Consulta general",
            fontFamily = SerifTitulos,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            color = TextoCuerpo,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 12.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = solicitud.datos.mensaje,
            fontFamily = SansCuerpo,
            fontSize = 14.sp,
            color = TextoSecundario,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 12.dp)
        )
        solicitud.errorSync?.let {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "No se pudo enviar: $it. Toca Editar para corregirla.",
                fontFamily = SansCuerpo,
                fontSize = 13.sp,
                color = TextoError,
                modifier = Modifier.padding(end = 12.dp)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatearFecha(solicitud.fechaCreacion),
                fontFamily = SansCuerpo,
                fontSize = 13.sp,
                color = TextoChip,
                modifier = Modifier.weight(1f)
            )
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                tooltip = { PlainTooltip { Text("Ya fue respondida: no se puede editar") } },
                state = tooltip
            ) {
                IconButton(
                    onClick = { if (solicitud.editable) onEditar() else scope.launch { tooltip.show() } },
                    modifier = Modifier.semantics {
                        contentDescription = "Editar solicitud"
                        if (!solicitud.editable) stateDescription = "No disponible: la solicitud ya fue respondida"
                    }
                ) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = null,
                        tint = if (solicitud.editable) Link else Etiqueta.copy(alpha = 0.38f)
                    )
                }
            }
            IconButton(onClick = onEliminar) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Eliminar solicitud", tint = Etiqueta)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, backgroundColor = 0xFFF8F4EE)
@Composable
private fun TarjetaSolicitudPreview() {
    val datos = DatosSolicitud(
        "Camila Fuentes", "Constructora Ñuble Sur", "camila@ejemplo.cl", PerfilUsuario.EMPRESA,
        "Nos interesa conocer los ensayos de uniones mecánicas para CLT en zonas sísmicas.", 1
    )
    CIMUCETheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TarjetaSolicitud(
                Solicitud(1, 10, datos, EstadoSolicitud.PENDIENTE, 1_764_200_000_000, pendienteSync = true),
                "Sistema de Uniones Mecánicas para CLT en Zonas Sísmicas", {}, {}
            )
            TarjetaSolicitud(
                Solicitud(2, 11, datos.copy(idProyecto = null), EstadoSolicitud.EN_REVISION, 1_764_100_000_000, pendienteSync = false),
                null, {}, {}
            )
            TarjetaSolicitud(
                Solicitud(3, 12, datos, EstadoSolicitud.RESPONDIDA, 1_764_000_000_000, pendienteSync = false),
                "Edificio Experimental de Seis Pisos en Madera", {}, {}
            )
            TarjetaSolicitud(
                Solicitud(4, null, datos, EstadoSolicitud.PENDIENTE, 1_764_000_000_000, true, "Debe ser un email válido"),
                null, {}, {}
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ChipEstadoSolicitudPreview() {
    CIMUCETheme {
        Row(Modifier.background(Color.White).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EstadoSolicitud.entries.forEach { ChipEstadoSolicitud(it) }
        }
    }
}
