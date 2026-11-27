package cl.uc.cimuce.domain.qr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QrParserTest {

    @Test
    fun `texto plano valido`() {
        assertEquals("CIMUC-P-001", QrParser.parsear("CIMUC-P-001"))
        assertEquals("CIMUC-P-012", QrParser.parsear("CIMUC-P-012"))
    }

    @Test
    fun `normaliza minusculas y espacios`() {
        assertEquals("CIMUC-P-004", QrParser.parsear("  cimuc-p-004 \n"))
        assertEquals("CIMUC-P-004", QrParser.parsear("Cimuc-P-004"))
    }

    @Test
    fun `acepta la URI cimuc proyecto`() {
        assertEquals("CIMUC-P-007", QrParser.parsear("cimuc://proyecto/CIMUC-P-007"))
        assertEquals("CIMUC-P-007", QrParser.parsear("CIMUC://PROYECTO/cimuc-p-007/"))
        assertEquals("CIMUC-P-007", QrParser.parsear(" cimuc://proyecto/CIMUC-P-007 "))
    }

    @Test
    fun `rechaza todo lo demas`() {
        listOf(
            null, "", "   ", "CIMUC-P-01", "CIMUC-P-0001", "CIMUC-P-ABC", "CIMUC-X-001", "CIMUC P 001",
            "https://cimuc.cl/CIMUC-P-001", "cimuc://otro/CIMUC-P-001", "cimuc://proyecto/", "CIMUC-P-001 extra",
            "XCIMUC-P-001", "WIFI:S:red;T:WPA;P:clave;;"
        ).forEach { assertNull(it.toString(), QrParser.parsear(it)) }
    }
}
