package cl.uc.cimuce.ui.screens.inicio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Dehaze
import androidx.compose.material.icons.filled.FilterDrama
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.uc.cimuce.domain.clima.CalculadoraHumedadMadera
import cl.uc.cimuce.domain.clima.Ciudad
import cl.uc.cimuce.domain.clima.ClasificacionCHE
import cl.uc.cimuce.domain.clima.ClimaMadera
import cl.uc.cimuce.domain.clima.CodigosClima
import cl.uc.cimuce.domain.clima.IconoClima
import cl.uc.cimuce.domain.clima.PuntoHorario
import cl.uc.cimuce.ui.UiState
import cl.uc.cimuce.ui.components.BloqueCargando
import cl.uc.cimuce.ui.components.ChipFiltro
import cl.uc.cimuce.ui.components.EtiquetaSeccion
import cl.uc.cimuce.ui.theme.Blanco
import cl.uc.cimuce.ui.theme.BordeSuave
import cl.uc.cimuce.ui.theme.CIMUCETheme
import cl.uc.cimuce.ui.theme.ChipAmbarFondo
import cl.uc.cimuce.ui.theme.ChipAmbarTexto
import cl.uc.cimuce.ui.theme.ChipCafeFondo
import cl.uc.cimuce.ui.theme.ChipCafeTexto
import cl.uc.cimuce.ui.theme.ChipVerdeFondo
import cl.uc.cimuce.ui.theme.ChipVerdeTexto
import cl.uc.cimuce.ui.theme.Crema
import cl.uc.cimuce.ui.theme.Etiqueta
import cl.uc.cimuce.ui.theme.Link
import cl.uc.cimuce.ui.theme.SansCuerpo
import cl.uc.cimuce.ui.theme.SerifTitulos
import cl.uc.cimuce.ui.theme.TextoChip
import cl.uc.cimuce.ui.theme.TextoCuerpo
import cl.uc.cimuce.ui.theme.TextoSecundario
import cl.uc.cimuce.ui.theme.VerdeClaro
import cl.uc.cimuce.ui.theme.VerdeOscuro
import java.util.Locale

private val LocaleChile: Locale = Locale.forLanguageTag("es-CL")

/** 12,1 (coma decimal, como se escribe en Chile). */
fun formatoDecimal(valor: Double): String = String.format(LocaleChile, "%.1f", valor)

/** "hace un momento", "hace 5 min", "hace 2 h", "hace 3 días". */
fun haceCuanto(desdeMillis: Long, ahoraMillis: Long): String {
    val minutos = ((ahoraMillis - desdeMillis).coerceAtLeast(0)) / 60_000
    return when {
        minutos < 1 -> "hace un momento"
        minutos < 60 -> "hace $minutos min"
        minutos < 60 * 24 -> "hace ${minutos / 60} h"
        else -> "hace ${minutos / (60 * 24)} días"
    }
}

fun IconoClima.vector(): ImageVector = when (this) {
    IconoClima.DESPEJADO -> Icons.Filled.WbSunny
    IconoClima.PARCIAL -> Icons.Filled.FilterDrama
    IconoClima.NUBLADO -> Icons.Filled.Cloud
    IconoClima.NIEBLA -> Icons.Filled.Dehaze
    IconoClima.LLOVIZNA -> Icons.Filled.Grain
    IconoClima.LLUVIA -> Icons.Filled.Umbrella
    IconoClima.NIEVE -> Icons.Filled.AcUnit
    IconoClima.CHUBASCOS -> Icons.Filled.WaterDrop
    IconoClima.TORMENTA -> Icons.Filled.Thunderstorm
    IconoClima.DESCONOCIDO -> Icons.Filled.Cloud
}

private fun ClasificacionCHE.colores(): Pair<Color, Color> = when (this) {
    ClasificacionCHE.OPTIMO -> ChipVerdeFondo to ChipVerdeTexto
    ClasificacionCHE.MODERADO -> ChipAmbarFondo to ChipAmbarTexto
    ClasificacionCHE.ALTA -> ChipCafeFondo to ChipCafeTexto
}

/**
 * Sección "Condiciones para la madera hoy" de Inicio: etiqueta con ⓘ y la tarjeta.
 * Sus estados (carga/error) no afectan al resto de Inicio.
 */
@Composable
fun SeccionClima(
    estado: EstadoClima,
    onCiudad: (Ciudad) -> Unit,
    onReintentar: () -> Unit,
    modifier: Modifier = Modifier,
    ahora: () -> Long = System::currentTimeMillis
) {
    var mostrarInfo by rememberSaveable { mutableStateOf(false) }
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EtiquetaSeccion("Condiciones para la madera hoy", Modifier.weight(1f))
            IconButton(onClick = { mostrarInfo = true }) {
                Icon(Icons.Outlined.Info, contentDescription = "¿Qué es el CHE?", tint = Etiqueta)
            }
        }
        TarjetaClima(estado, onCiudad, onReintentar, ahora)
    }
    if (mostrarInfo) {
        AlertDialog(
            onDismissRequest = { mostrarInfo = false },
            containerColor = Blanco,
            icon = { Icon(Icons.Filled.Info, contentDescription = null, tint = VerdeOscuro) },
            title = { Text("¿Qué es el CHE?", fontFamily = SerifTitulos, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "El contenido de humedad de equilibrio (CHE) es la humedad que alcanza la madera cuando se " +
                        "estabiliza con la temperatura y la humedad del aire. Si se instala con una humedad muy distinta " +
                        "a la que tendrá en servicio, se contrae o se hincha: aparecen grietas, deformaciones y uniones " +
                        "flojas. Por eso conviene almacenarla protegida y montarla cuando el CHE es bajo.",
                    fontFamily = SansCuerpo,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { mostrarInfo = false }) {
                    Text("Entendido", fontFamily = SansCuerpo, fontWeight = FontWeight.SemiBold, color = Link)
                }
            }
        )
    }
}

@Composable
fun TarjetaClima(
    estado: EstadoClima,
    onCiudad: (Ciudad) -> Unit,
    onReintentar: () -> Unit,
    ahora: () -> Long = System::currentTimeMillis
) {
    val forma = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Blanco, forma)
            .border(1.dp, BordeSuave, forma)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Los 4 chips no caben en un teléfono: la fila se desplaza para dejar visible la ciudad elegida
        // (p. ej. Valdivia, la última, al reabrir la app).
        val desplazamiento = rememberScrollState()
        LaunchedEffect(estado.ciudad) {
            val maximo = snapshotFlow { desplazamiento.maxValue }.first { it < Int.MAX_VALUE }
            desplazamiento.animateScrollTo(if (estado.ciudad.ordinal >= 2) maximo else 0)
        }
        Row(
            modifier = Modifier.horizontalScroll(desplazamiento),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Ciudad.entries.forEach { c ->
                ChipFiltro(c.nombre, seleccionado = c == estado.ciudad, onClick = { onCiudad(c) }, pequeno = true)
            }
        }
        when (val contenido = estado.contenido) {
            UiState.Cargando -> ClimaCargando()
            is UiState.Error -> ClimaError(contenido.mensaje, onReintentar)
            is UiState.Exito -> ClimaContenido(contenido.datos, ahora())
        }
    }
}

@Composable
private fun ClimaContenido(clima: ClimaMadera, ahora: Long) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(clima.condicion.icono.vector(), contentDescription = null, tint = Etiqueta, modifier = Modifier.size(30.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "${formatoDecimal(clima.temperatura)}°",
                    fontFamily = SerifTitulos,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    color = TextoCuerpo
                )
            }
            Text(clima.condicion.descripcion, fontFamily = SansCuerpo, fontSize = 14.sp, color = TextoSecundario)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Humedad ${clima.humedad.toInt()} %", fontFamily = SansCuerpo, fontSize = 14.sp, color = TextoSecundario)
            Text(
                "CHE madera ${formatoDecimal(clima.che)} %",
                fontFamily = SansCuerpo,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = TextoCuerpo
            )
        }
    }
    ChipClasificacion(clima.clasificacion)
    if (clima.serieHoraria.isNotEmpty()) GraficoHumedad(clima.serieHoraria)
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (clima.desactualizado) {
            Icon(Icons.Filled.CloudOff, contentDescription = null, tint = TextoChip, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = if (clima.desactualizado) "Datos guardados · ${haceCuanto(clima.actualizadoEn, ahora)}"
            else "Fuente: Open-Meteo · actualizado ${haceCuanto(clima.actualizadoEn, ahora)}",
            fontFamily = SansCuerpo,
            fontSize = 12.sp,
            color = TextoChip
        )
    }
}

@Composable
private fun ChipClasificacion(clasificacion: ClasificacionCHE) {
    val (fondo, texto) = clasificacion.colores()
    Text(
        text = clasificacion.texto,
        color = texto,
        fontFamily = SansCuerpo,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        modifier = Modifier
            .background(fondo, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

/** 12 barras de humedad relativa (0–100 %) dibujadas con Canvas, con la hora bajo cada una. */
@Composable
private fun GraficoHumedad(serie: List<PuntoHorario>) {
    val min = serie.minOf { it.humedad }.toInt()
    val max = serie.maxOf { it.humedad }.toInt()
    Column(Modifier.semantics(mergeDescendants = true) {
        contentDescription = "Humedad de las próximas ${serie.size} horas: entre $min y $max por ciento"
    }) {
        Text("Humedad próximas ${serie.size} h", fontFamily = SansCuerpo, fontSize = 12.sp, color = TextoSecundario)
        Spacer(Modifier.height(8.dp))
        Canvas(Modifier.fillMaxWidth().height(64.dp)) {
            val ancho = size.width / serie.size
            val barra = ancho * 0.6f
            serie.forEachIndexed { i, p ->
                val alto = (p.humedad.coerceIn(0.0, 100.0) / 100.0).toFloat() * size.height
                val x = i * ancho + (ancho - barra) / 2
                // Fondo de la barra (100 %) y la barra con su valor.
                drawRoundRect(Crema, Offset(x, 0f), Size(barra, size.height), CornerRadius(barra / 3))
                drawRoundRect(
                    color = if (p.humedad > 85) VerdeOscuro else VerdeClaro.copy(alpha = 0.55f + 0.45f * (p.humedad / 100.0).toFloat()),
                    topLeft = Offset(x, size.height - alto),
                    size = Size(barra, alto),
                    cornerRadius = CornerRadius(barra / 3)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth()) {
            serie.forEach { p ->
                Text(p.hora, fontFamily = SansCuerpo, fontSize = 10.sp, color = TextoChip, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ClimaCargando() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.semantics { contentDescription = "Cargando el clima" }) {
        Row {
            BloqueCargando(Modifier.width(120.dp).height(40.dp), RoundedCornerShape(10.dp))
            Spacer(Modifier.weight(1f))
            BloqueCargando(Modifier.width(110.dp).height(40.dp), RoundedCornerShape(10.dp))
        }
        BloqueCargando(Modifier.width(190.dp).height(28.dp), RoundedCornerShape(8.dp))
        BloqueCargando(Modifier.fillMaxWidth().height(80.dp), RoundedCornerShape(10.dp))
    }
}

@Composable
private fun ClimaError(mensaje: String, onReintentar: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.CloudOff, contentDescription = null, tint = Etiqueta, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Text(mensaje, fontFamily = SansCuerpo, fontSize = 14.sp, color = TextoSecundario, modifier = Modifier.weight(1f))
        TextButton(onClick = onReintentar) {
            Text("Reintentar", fontFamily = SansCuerpo, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Link)
        }
    }
}

// ---------------------------------------------------------------- previews

private fun climaDeEjemplo(humedad: Double, temp: Double, codigo: Int, desactualizado: Boolean = false): ClimaMadera {
    val che = CalculadoraHumedadMadera.calcularCHE(temp, humedad)
    return ClimaMadera(
        ciudad = Ciudad.SANTIAGO,
        temperatura = temp,
        humedad = humedad,
        che = che,
        clasificacion = CalculadoraHumedadMadera.clasificar(che),
        condicion = CodigosClima.describir(codigo),
        serieHoraria = listOf(71, 73, 75, 77, 79, 82, 85, 88, 90, 85, 75, 64).mapIndexed { i, h ->
            PuntoHorario("%02d".format((23 + i) % 24), h.toDouble(), 18.0)
        },
        actualizadoEn = 1_000_000L - 5 * 60_000L,
        desactualizado = desactualizado
    )
}

@Preview(showBackground = true, widthDp = 360, backgroundColor = 0xFFF8F4EE)
@Composable
private fun TarjetaClimaPreview() {
    CIMUCETheme {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            SeccionClima(EstadoClima(Ciudad.SANTIAGO, UiState.Exito(climaDeEjemplo(65.0, 21.0, 2))), {}, {}, ahora = { 1_000_000L })
            TarjetaClima(EstadoClima(Ciudad.VALDIVIA, UiState.Exito(climaDeEjemplo(92.0, 9.0, 63, desactualizado = true))), {}, {}, ahora = { 1_000_000L + 2 * 3_600_000L })
        }
    }
}

@Preview(showBackground = true, widthDp = 360, backgroundColor = 0xFFF8F4EE)
@Composable
private fun TarjetaClimaEstadosPreview() {
    CIMUCETheme {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            TarjetaClima(EstadoClima(Ciudad.TEMUCO, UiState.Cargando), {}, {})
            TarjetaClima(EstadoClima(Ciudad.CONCEPCION, UiState.Error("Sin conexión: aún no hay datos del clima guardados")), {}, {})
            TarjetaClima(EstadoClima(Ciudad.SANTIAGO, UiState.Exito(climaDeEjemplo(78.0, 15.0, 3))), {}, {})
        }
    }
}
