package cl.uc.cimuce.domain.clima

/** Zonas forestales relevantes para la construcción en madera. */
enum class Ciudad(val nombre: String, val latitud: Double, val longitud: Double) {
    SANTIAGO("Santiago", -33.45, -70.67),
    CONCEPCION("Concepción", -36.83, -73.05),
    TEMUCO("Temuco", -38.74, -72.60),
    VALDIVIA("Valdivia", -39.81, -73.25)
}

/** Una hora del pronóstico; hora es "HH" en hora local de Chile. */
data class PuntoHorario(val hora: String, val humedad: Double, val temperatura: Double)

/** Condiciones para la madera en una ciudad: lo que muestra la tarjeta de Inicio. */
data class ClimaMadera(
    val ciudad: Ciudad,
    val temperatura: Double,
    val humedad: Double,
    val che: Double,
    val clasificacion: ClasificacionCHE,
    val condicion: CondicionClima,
    val serieHoraria: List<PuntoHorario>,
    /** epoch millis de cuando se descargó de Open-Meteo. */
    val actualizadoEn: Long,
    /** true si viene del caché porque no se pudo actualizar. */
    val desactualizado: Boolean = false
)
