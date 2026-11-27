package cl.uc.cimuce.domain.clima

/**
 * Contenido de humedad de equilibrio (CHE) de la madera según la ecuación de Hailwood–Horrobin
 * con los coeficientes de Simpson (1973), la misma del USDA Wood Handbook (cap. 4).
 * Kotlin puro (sin Android) para poder testearla en la JVM.
 */
object CalculadoraHumedadMadera {

    /**
     * @param temperaturaC temperatura del aire en °C (se convierte a °F, como la fórmula original).
     * @param humedadRelativa humedad relativa en % (0–100; fuera de rango se acota).
     * @return CHE en % (masa de agua / masa de madera seca).
     */
    fun calcularCHE(temperaturaC: Double, humedadRelativa: Double): Double {
        val t = temperaturaC * 9.0 / 5.0 + 32.0
        val h = humedadRelativa.coerceIn(0.0, 100.0) / 100.0
        val w = 330.0 + 0.452 * t + 0.00415 * t * t
        val k = 0.791 + 0.000463 * t - 0.000000844 * t * t
        val k1 = 6.34 + 0.000775 * t - 0.0000935 * t * t
        val k2 = 1.09 + 0.0284 * t - 0.0000904 * t * t
        val kh = k * h
        val termino1 = kh / (1 - kh)
        val termino2 = (k1 * kh + 2 * k1 * k2 * kh * kh) / (1 + k1 * kh + k1 * k2 * kh * kh)
        return 1800.0 / w * (termino1 + termino2)
    }

    fun clasificar(che: Double): ClasificacionCHE = when {
        che < LIMITE_OPTIMO -> ClasificacionCHE.OPTIMO
        che <= LIMITE_MODERADO -> ClasificacionCHE.MODERADO
        else -> ClasificacionCHE.ALTA
    }

    const val LIMITE_OPTIMO = 12.0
    const val LIMITE_MODERADO = 16.0
}

/** Recomendación para trabajar con madera según el CHE. */
enum class ClasificacionCHE(val texto: String) {
    /** CHE < 12 % */
    OPTIMO("Óptimo para obra"),

    /** 12 % ≤ CHE ≤ 16 % */
    MODERADO("Moderado · proteger el material"),

    /** CHE > 16 % */
    ALTA("Alta humedad · almacenar bajo techo")
}
