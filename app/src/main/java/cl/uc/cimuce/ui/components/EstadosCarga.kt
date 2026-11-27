package cl.uc.cimuce.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.uc.cimuce.ui.theme.Blanco
import cl.uc.cimuce.ui.theme.BordeChip
import cl.uc.cimuce.ui.theme.BordeSuave
import cl.uc.cimuce.ui.theme.CIMUCETheme
import cl.uc.cimuce.ui.theme.Etiqueta
import cl.uc.cimuce.ui.theme.Link
import cl.uc.cimuce.ui.theme.SansCuerpo
import cl.uc.cimuce.ui.theme.SerifTitulos
import cl.uc.cimuce.ui.theme.TextoCuerpo
import cl.uc.cimuce.ui.theme.TextoSecundario

/** Bloque gris que "respira": placeholder de carga con la misma paleta suave de la app. */
@Composable
fun BloqueCargando(modifier: Modifier = Modifier, forma: Shape = RoundedCornerShape(16.dp)) {
    val transicion = rememberInfiniteTransition(label = "shimmer")
    val alpha by transicion.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 850), RepeatMode.Reverse),
        label = "alpha"
    )
    Box(modifier.clip(forma).background(BordeSuave.copy(alpha = alpha)))
}

/** Placeholder de una tarjeta de lista (imagen a la izquierda y dos líneas de texto). */
@Composable
fun TarjetaCargando(modifier: Modifier = Modifier, alto: Dp = 96.dp) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(alto)
            .background(Blanco, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BloqueCargando(Modifier.size(alto - 24.dp), RoundedCornerShape(12.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BloqueCargando(Modifier.fillMaxWidth(0.85f).height(14.dp), RoundedCornerShape(7.dp))
            BloqueCargando(Modifier.fillMaxWidth(0.55f).height(12.dp), RoundedCornerShape(6.dp))
        }
    }
}

/** Varias tarjetas de carga seguidas, con la semántica de "cargando" para lectores de pantalla. */
@Composable
fun ListaCargando(cantidad: Int = 4, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.semantics { contentDescription = "Cargando contenido" },
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        repeat(cantidad) { TarjetaCargando() }
    }
}

/** Aviso discreto cuando el último refresco falló: la app sigue mostrando lo guardado en el dispositivo. */
@Composable
fun BannerSinConexion(onReintentar: () -> Unit, modifier: Modifier = Modifier) {
    val forma = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Blanco, forma)
            .border(1.dp, BordeChip, forma)
            .padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.CloudOff, contentDescription = null, tint = Etiqueta, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            text = "Sin conexión · datos guardados",
            fontFamily = SansCuerpo,
            fontSize = 13.sp,
            color = TextoSecundario,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onReintentar) {
            Text("Reintentar", fontFamily = SansCuerpo, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Link)
        }
    }
}

/** Estado de error a pantalla completa (solo si no hay ningún dato que mostrar). */
@Composable
fun EstadoError(mensaje: String, onReintentar: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Filled.CloudOff, contentDescription = null, tint = Etiqueta, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(14.dp))
        Text(
            text = mensaje,
            fontFamily = SerifTitulos,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = TextoCuerpo,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        TextButton(onClick = onReintentar) {
            Text("Reintentar", fontFamily = SansCuerpo, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Link)
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun EstadosCargaPreview() {
    CIMUCETheme {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            BannerSinConexion(onReintentar = {})
            ListaCargando(cantidad = 2)
        }
    }
}
