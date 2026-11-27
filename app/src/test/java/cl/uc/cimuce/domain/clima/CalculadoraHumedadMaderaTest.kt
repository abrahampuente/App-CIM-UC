package cl.uc.cimuce.domain.clima

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculadoraHumedadMaderaTest {

    private val calc = CalculadoraHumedadMadera

    @Test
    fun `valores de referencia del Wood Handbook`() {
        assertEquals(12.0, calc.calcularCHE(21.0, 65.0), 0.5)
        assertEquals(6.0, calc.calcularCHE(21.0, 30.0), 0.5)
        // Otros puntos de la tabla 4-2 del Wood Handbook (≈ 70 °F): 50 % → 9,2 %; 80 % → 16,0 %.
        assertEquals(9.2, calc.calcularCHE(21.1, 50.0), 0.5)
        assertEquals(16.0, calc.calcularCHE(21.1, 80.0), 0.5)
    }

    @Test
    fun `humedad 0 da CHE 0 y humedad 100 se acerca a la saturacion de las fibras`() {
        assertEquals(0.0, calc.calcularCHE(21.0, 0.0), 1e-9)
        val saturado = calc.calcularCHE(21.0, 100.0)
        assertTrue("CHE al 100 % = $saturado", saturado in 25.0..32.0)
    }

    @Test
    fun `entradas fuera de rango se acotan a 0-100 por ciento`() {
        assertEquals(calc.calcularCHE(21.0, 0.0), calc.calcularCHE(21.0, -15.0), 1e-9)
        assertEquals(calc.calcularCHE(21.0, 100.0), calc.calcularCHE(21.0, 140.0), 1e-9)
    }

    @Test
    fun `temperaturas extremas dan valores finitos y razonables`() {
        listOf(-20.0, 0.0, 40.0, 60.0).forEach { t ->
            val che = calc.calcularCHE(t, 80.0)
            assertTrue("CHE($t °C, 80 %) = $che", che.isFinite() && che in 5.0..25.0)
        }
    }

    @Test
    fun `a mayor humedad mayor CHE`() {
        val valores = (0..100 step 10).map { calc.calcularCHE(15.0, it.toDouble()) }
        assertEquals(valores.sorted(), valores)
    }

    @Test
    fun `limites de la clasificacion`() {
        assertEquals(ClasificacionCHE.OPTIMO, calc.clasificar(0.0))
        assertEquals(ClasificacionCHE.OPTIMO, calc.clasificar(11.99))
        assertEquals(ClasificacionCHE.MODERADO, calc.clasificar(12.0))
        assertEquals(ClasificacionCHE.MODERADO, calc.clasificar(16.0))
        assertEquals(ClasificacionCHE.ALTA, calc.clasificar(16.01))
        assertEquals("Alta humedad · almacenar bajo techo", calc.clasificar(28.0).texto)
    }

    @Test
    fun `codigos WMO a descripcion e icono`() {
        assertEquals(CondicionClima("Despejado", IconoClima.DESPEJADO), CodigosClima.describir(0))
        assertEquals(IconoClima.PARCIAL, CodigosClima.describir(2).icono)
        assertEquals("Niebla", CodigosClima.describir(48).descripcion)
        assertEquals(IconoClima.LLUVIA, CodigosClima.describir(63).icono)
        assertEquals(IconoClima.TORMENTA, CodigosClima.describir(99).icono)
        assertEquals(IconoClima.DESCONOCIDO, CodigosClima.describir(42).icono)
    }
}
