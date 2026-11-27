package cl.uc.cimuce.ui.screens.solicitud

import cl.uc.cimuce.data.model.PerfilUsuario
import org.junit.Assert.assertEquals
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
        val largo = "a".repeat(115) + "@b.cl" // 120
        assertNull(errores(valido.copy(email = largo))[CampoSolicitud.EMAIL])
        assertEquals("No puede superar 120 caracteres", errores(valido.copy(email = "a$largo"))[CampoSolicitud.EMAIL])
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
