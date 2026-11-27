package cl.uc.cimuce.domain.clima

/** Ícono genérico del clima (la UI lo traduce a un ícono Material). */
enum class IconoClima { DESPEJADO, PARCIAL, NUBLADO, NIEBLA, LLOVIZNA, LLUVIA, NIEVE, CHUBASCOS, TORMENTA, DESCONOCIDO }

data class CondicionClima(val descripcion: String, val icono: IconoClima)

/** Códigos WMO que usa Open-Meteo en weather_code → texto corto en español. */
object CodigosClima {
    fun describir(codigo: Int): CondicionClima = when (codigo) {
        0 -> CondicionClima("Despejado", IconoClima.DESPEJADO)
        1 -> CondicionClima("Mayormente despejado", IconoClima.DESPEJADO)
        2 -> CondicionClima("Parcialmente nublado", IconoClima.PARCIAL)
        3 -> CondicionClima("Nublado", IconoClima.NUBLADO)
        45, 48 -> CondicionClima("Niebla", IconoClima.NIEBLA)
        51, 53, 55 -> CondicionClima("Llovizna", IconoClima.LLOVIZNA)
        56, 57 -> CondicionClima("Llovizna helada", IconoClima.LLOVIZNA)
        61 -> CondicionClima("Lluvia débil", IconoClima.LLUVIA)
        63 -> CondicionClima("Lluvia", IconoClima.LLUVIA)
        65 -> CondicionClima("Lluvia intensa", IconoClima.LLUVIA)
        66, 67 -> CondicionClima("Lluvia helada", IconoClima.LLUVIA)
        71, 73, 75 -> CondicionClima("Nieve", IconoClima.NIEVE)
        77 -> CondicionClima("Granos de nieve", IconoClima.NIEVE)
        80, 81 -> CondicionClima("Chubascos", IconoClima.CHUBASCOS)
        82 -> CondicionClima("Chubascos intensos", IconoClima.CHUBASCOS)
        85, 86 -> CondicionClima("Chubascos de nieve", IconoClima.NIEVE)
        95 -> CondicionClima("Tormenta", IconoClima.TORMENTA)
        96, 99 -> CondicionClima("Tormenta con granizo", IconoClima.TORMENTA)
        else -> CondicionClima("Condición sin descripción", IconoClima.DESCONOCIDO)
    }
}
