package cl.uc.cimuce.ui.screens.solicitud

import cl.uc.cimuce.data.model.PerfilUsuario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidadorSolicitudTest {

    private val valido = CamposSolicitud(
        nombre = "Camila Fuentes",
        organizacion = "Constructora Ñuble Sur",
        email = "camila.fuentes@ejemplo.cl",
        perfil = PerfilUsuario.EMPRESA,
        mensaje = "Nos interesa conocer los ensayos."
    )

    private fun errores(c: CamposSolicitud) = ValidadorSolicitud.validar(c)

    @Test
    fun `un formulario completo es valido`() {
        assertTrue(errores(valido).isEmpty())
    }

    @Test
    fun `nombre - limites 2 y 80 sin contar espacios extremos`() {
        assertEquals("Es obligatorio", errores(valido.copy(nombre = "   "))[CampoSolicitud.NOMBRE])
        assertEquals("Debe tener entre 2 y 80 caracteres", errores(valido.copy(nombre = " A "))[CampoSolicitud.NOMBRE])
        assertNull(errores(valido.copy(nombre = "Al"))[CampoSolicitud.NOMBRE])
        assertNull(errores(valido.copy(nombre = "a".repeat(80)))[CampoSolicitud.NOMBRE])
        assertEquals("Debe tener entre 2 y 80 caracteres", errores(valido.copy(nombre = "a".repeat(81)))[CampoSolicitud.NOMBRE])
    }

    @Test
    fun `organizacion - limites 2 y 120`() {
        assertNull(errores(valido.copy(organizacion = "UC"))[CampoSolicitud.ORGANIZACION])
        assertNull(errores(valido.copy(organizacion = "o".repeat(120)))[CampoSolicitud.ORGANIZACION])
        assertEquals("Debe tener entre 2 y 120 caracteres", errores(valido.copy(organizacion = "o".repeat(121)))[CampoSolicitud.ORGANIZACION])
        assertEquals("Es obligatorio", errores(valido.copy(organizacion = ""))[CampoSolicitud.ORGANIZACION])
    }

    @Test
    fun `email - mismo patron que el backend y maximo 120`() {
        listOf("a@b.cl", " camila@ejemplo.cl ", "c.f+cim@sub.dominio.com").forEach {
            assertNull(it, errores(valido.copy(email = it))[CampoSolicitud.EMAIL])
        }
        listOf("camila", "camila@", "camila@ejemplo", "a@b", "a b@c.cl", "a@b.c", "a@@b.cl").forEach {
            assertEquals(it, "Debe ser un email válido", errores(valido.copy(email = it))[CampoSolicitud.EMAIL])
        }
        assertEquals("Es obligatorio", errores(valido.copy(email = ""))[CampoSolicitud.EMAIL])
        // 120 caracteres con la parte local dentro del máximo de 64 (60 + "@" + 56 + ".cl").
        val largo = "a".repeat(60) + "@" + "d".repeat(56) + ".cl"
        assertEquals(120, largo.length)
        assertNull(errores(valido.copy(email = largo))[CampoSolicitud.EMAIL])
        assertEquals("No puede superar 120 caracteres", errores(valido.copy(email = "a$largo"))[CampoSolicitud.EMAIL])
    }

    /**
     * Mismos casos que se probaron contra ms-vinculacion (POST /solicitudes): 201 ⇒ válido, 400 ⇒ inválido.
     * En especial, "camila@ejemplo..cl" pasaba la regex anterior de la app y el backend lo rechazaba.
     */
    @Test
    fun `email - alineado con Hibernate Validator del backend`() {
        val aceptados = listOf(
            "camila@ejemplo.cl", "c.f+cim@sub.dominio.com", "a_b-c@b-c.cl", "x@dominio.museum",
            "Camila@Ejemplo.CL", "camila@ejem_plo.cl", "a".repeat(64) + "@b.cl"
        )
        val rechazados = listOf(
            "camila@ejemplo..cl", ".camila@ejemplo.cl", "camila.@ejemplo.cl", "ca..mila@ejemplo.cl",
            "camila@.ejemplo.cl", "camila@ejemplo.cl.", "camila@-ejemplo.cl", "camila@ejemplo-.cl",
            "camila@ejemplo.c", "camila@ejemplo", "a b@c.cl", "camila@@ejemplo.cl", "a".repeat(65) + "@b.cl",
            "@ejemplo.cl", "camila@"
        )
        aceptados.forEach { assertTrue(it, ValidadorSolicitud.emailValido(it)) }
        rechazados.forEach { assertFalse(it, ValidadorSolicitud.emailValido(it)) }
        assertEquals("Debe ser un email válido", errores(valido.copy(email = "camila@ejemplo..cl"))[CampoSolicitud.EMAIL])
    }

    @Test
    fun `email - etiquetas de dominio de hasta 63 caracteres`() {
        assertTrue(ValidadorSolicitud.emailValido("a@" + "d".repeat(63) + ".cl"))
        assertFalse(ValidadorSolicitud.emailValido("a@" + "d".repeat(64) + ".cl"))
    }

    @Test
    fun `mensaje - limites 10 y 1000`() {
        assertEquals("Debe tener entre 10 y 1000 caracteres", errores(valido.copy(mensaje = "123456789"))[CampoSolicitud.MENSAJE])
        assertNull(errores(valido.copy(mensaje = "1234567890"))[CampoSolicitud.MENSAJE])
        assertNull(errores(valido.copy(mensaje = "m".repeat(1000)))[CampoSolicitud.MENSAJE])
        assertEquals("Debe tener entre 10 y 1000 caracteres", errores(valido.copy(mensaje = "m".repeat(1001)))[CampoSolicitud.MENSAJE])
        assertEquals("Debe tener entre 10 y 1000 caracteres", errores(valido.copy(mensaje = "   123456789   "))[CampoSolicitud.MENSAJE])
    }

    @Test
    fun `perfil obligatorio y proyecto opcional`() {
        assertEquals("Elige un perfil", errores(valido.copy(perfil = null))[CampoSolicitud.PERFIL])
        assertNull(errores(valido.copy(idProyecto = null))[CampoSolicitud.PROYECTO])
    }

    @Test
    fun `aDatos envia el texto sin espacios extremos`() {
        val d = valido.copy(nombre = "  Camila  ", mensaje = " Mensaje de prueba ").aDatos()
        assertEquals("Camila", d.nombre)
        assertEquals("Mensaje de prueba", d.mensaje)
    }

    @Test
    fun `los campos del backend se reconocen`() {
        assertEquals(CampoSolicitud.PROYECTO, CampoSolicitud.deServidor("idProyecto"))
        assertNull(CampoSolicitud.deServidor("dispositivoId"))
    }
}
