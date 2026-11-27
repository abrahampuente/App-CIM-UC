package cl.uc.cimuce.domain.clima

import org.junit.Assert.assertEquals
import org.junit.Test

/** Tabla WMO weather_code → texto e ícono (todos los códigos que documenta Open-Meteo). */
class CodigosClimaTest {

    private val esperado = mapOf(
        0 to ("Despejado" to IconoClima.DESPEJADO),
        1 to ("Mayormente despejado" to IconoClima.DESPEJADO),
        2 to ("Parcialmente nublado" to IconoClima.PARCIAL),
        3 to ("Nublado" to IconoClima.NUBLADO),
        45 to ("Niebla" to IconoClima.NIEBLA), 48 to ("Niebla" to IconoClima.NIEBLA),
        51 to ("Llovizna" to IconoClima.LLOVIZNA), 53 to ("Llovizna" to IconoClima.LLOVIZNA), 55 to ("Llovizna" to IconoClima.LLOVIZNA),
        56 to ("Llovizna helada" to IconoClima.LLOVIZNA), 57 to ("Llovizna helada" to IconoClima.LLOVIZNA),
        61 to ("Lluvia débil" to IconoClima.LLUVIA), 63 to ("Lluvia" to IconoClima.LLUVIA), 65 to ("Lluvia intensa" to IconoClima.LLUVIA),
        66 to ("Lluvia helada" to IconoClima.LLUVIA), 67 to ("Lluvia helada" to IconoClima.LLUVIA),
        71 to ("Nieve" to IconoClima.NIEVE), 73 to ("Nieve" to IconoClima.NIEVE), 75 to ("Nieve" to IconoClima.NIEVE),
        77 to ("Granos de nieve" to IconoClima.NIEVE),
        80 to ("Chubascos" to IconoClima.CHUBASCOS), 81 to ("Chubascos" to IconoClima.CHUBASCOS),
        82 to ("Chubascos intensos" to IconoClima.CHUBASCOS),
        85 to ("Chubascos de nieve" to IconoClima.NIEVE), 86 to ("Chubascos de nieve" to IconoClima.NIEVE),
        95 to ("Tormenta" to IconoClima.TORMENTA),
        96 to ("Tormenta con granizo" to IconoClima.TORMENTA), 99 to ("Tormenta con granizo" to IconoClima.TORMENTA)
    )

    @Test
    fun dadoCadaCodigoWmo_cuandoSeDescribe_entoncesTextoEIconoCorrectos() {
        esperado.forEach { (codigo, par) ->
            assertEquals("código $codigo", CondicionClima(par.first, par.second), CodigosClima.describir(codigo))
        }
    }

    @Test
    fun dadoUnCodigoNoDocumentado_cuandoSeDescribe_entoncesCondicionDesconocida() {
        listOf(-1, 4, 50, 100).forEach {
            assertEquals(IconoClima.DESCONOCIDO, CodigosClima.describir(it).icono)
        }
    }
}
