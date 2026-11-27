package cl.uc.cimuce.ui.screens.solicitud

import cl.uc.cimuce.data.model.DatosSolicitud
import cl.uc.cimuce.data.model.EstadoSolicitud
import cl.uc.cimuce.data.model.PerfilUsuario
import cl.uc.cimuce.data.model.Solicitud
import cl.uc.cimuce.data.prefs.PreferenciasRepository
import cl.uc.cimuce.data.repository.CatalogoRepository
import cl.uc.cimuce.data.sync.ResultadoEnvio
import cl.uc.cimuce.data.sync.VinculacionRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FormularioSolicitudViewModelTest {

    private val vinculacion = mockk<VinculacionRepository>()
    private val catalogo = mockk<CatalogoRepository> { every { observarTodos() } returns flowOf(emptyList()) }
    private val preferencias = mockk<PreferenciasRepository> { every { perfil } returns flowOf(PerfilUsuario.ACADEMIA) }
    private lateinit var vm: FormularioSolicitudViewModel

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        vm = FormularioSolicitudViewModel(vinculacion, catalogo, preferencias)
    }

    @After
    fun limpiar() = Dispatchers.resetMain()

    private fun llenarValido() {
        vm.cambiarNombre("Camila Fuentes")
        vm.cambiarOrganizacion("Constructora Ñuble Sur")
        vm.cambiarEmail("camila@ejemplo.cl")
        vm.cambiarMensaje("Nos interesa conocer los ensayos.")
    }

    @Test
    fun `nuevo - precarga perfil de DataStore, proyecto y mensaje de la apertura`() {
        vm.iniciar(AperturaFormulario(idProyecto = 4, mensaje = "Me interesa colaborar con Dra. Valentina…"))
        val c = vm.estado.value.campos
        assertEquals(PerfilUsuario.ACADEMIA, c.perfil)
        assertEquals(4, c.idProyecto)
        assertEquals("Me interesa colaborar con Dra. Valentina…", c.mensaje)
        assertEquals("Enviar solicitud", vm.estado.value.textoBoton)
    }

    @Test
    fun `con errores no sale ninguna request y se muestran todos`() = runTest {
        vm.iniciar(AperturaFormulario())
        vm.cambiarNombre("A")
        vm.enviar()

        val e = vm.estado.value
        coVerify(exactly = 0) { vinculacion.crearSolicitud(any()) }
        assertEquals("Debe tener entre 2 y 80 caracteres", e.errorDe(CampoSolicitud.NOMBRE))
        assertEquals("Es obligatorio", e.errorDe(CampoSolicitud.EMAIL))
        assertFalse(e.enviando)
    }

    @Test
    fun `el error de un campo aparece al perder el foco, no antes`() {
        vm.iniciar(AperturaFormulario())
        vm.cambiarEmail("camila@")
        assertNull(vm.estado.value.errorDe(CampoSolicitud.EMAIL))
        vm.perderFoco(CampoSolicitud.EMAIL)
        assertEquals("Debe ser un email válido", vm.estado.value.errorDe(CampoSolicitud.EMAIL))
        assertNull("los demás siguen sin marcar", vm.estado.value.errorDe(CampoSolicitud.NOMBRE))
    }

    @Test
    fun `envio exitoso produce el DialogExito de solicitud enviada`() = runTest {
        coEvery { vinculacion.crearSolicitud(any()) } returns ResultadoEnvio.Enviada(1)
        vm.iniciar(AperturaFormulario())
        llenarValido()

        vm.enviar()

        assertEquals("¡Solicitud enviada con éxito!", vm.estado.value.resultado?.titulo)
        coVerify { vinculacion.crearSolicitud(DatosSolicitud("Camila Fuentes", "Constructora Ñuble Sur", "camila@ejemplo.cl", PerfilUsuario.ACADEMIA, "Nos interesa conocer los ensayos.", null)) }
        vm.consumirResultado()
        assertNull(vm.estado.value.resultado)
    }

    @Test
    fun `sin conexion queda guardada con el mensaje pedido`() = runTest {
        coEvery { vinculacion.crearSolicitud(any()) } returns ResultadoEnvio.Pendiente(1)
        vm.iniciar(AperturaFormulario())
        llenarValido()
        vm.enviar()
        assertEquals("Guardada · se enviará al recuperar conexión", vm.estado.value.resultado?.mensaje)
    }

    @Test
    fun `400 del servidor se muestra en cada campo y pasa a editar el registro guardado`() = runTest {
        coEvery { vinculacion.crearSolicitud(any()) } returns ResultadoEnvio.Rechazada(
            localId = 5, mensaje = "La solicitud tiene campos inválidos",
            campos = mapOf("email" to "debe ser un email válido", "dispositivoId" to "debe ser un UUID válido")
        )
        coEvery { vinculacion.actualizarSolicitud(5, any()) } returns ResultadoEnvio.Enviada(5)
        vm.iniciar(AperturaFormulario())
        llenarValido()

        vm.enviar()
        val e = vm.estado.value
        assertEquals("Debe ser un email válido", e.errorDe(CampoSolicitud.EMAIL))
        assertEquals(5L, e.localIdEdicion)
        assertTrue(e.mensajeGeneral!!.contains("dispositivoId"))
        assertNull(e.resultado)

        vm.cambiarEmail("camila.fuentes@ejemplo.cl") // corregir borra el error del servidor
        assertNull(vm.estado.value.errorDe(CampoSolicitud.EMAIL))
        vm.enviar()
        coVerify { vinculacion.actualizarSolicitud(5, any()) }
        assertEquals("¡Solicitud enviada con éxito!", vm.estado.value.resultado?.titulo)
    }

    @Test
    fun `edicion - precarga la solicitud y guarda cambios`() = runTest {
        val datos = DatosSolicitud("Camila", "Org", "c@e.cl", PerfilUsuario.EMPRESA, "Mensaje original de prueba", 2)
        every { vinculacion.observarSolicitud(3) } returns flowOf(
            Solicitud(3, 9, datos, EstadoSolicitud.PENDIENTE, 1, false, "Debe corregir", mapOf("email" to "debe ser un email válido"))
        )
        coEvery { vinculacion.actualizarSolicitud(3, any()) } returns ResultadoEnvio.Enviada(3)

        vm.iniciar(AperturaFormulario(localIdEdicion = 3))
        assertEquals(datos.mensaje, vm.estado.value.campos.mensaje)
        assertEquals("Debe ser un email válido", vm.estado.value.errorDe(CampoSolicitud.EMAIL))
        assertEquals("Guardar cambios", vm.estado.value.textoBoton)

        vm.cambiarEmail("camila@ejemplo.cl")
        vm.enviar()
        assertEquals("¡Cambios guardados!", vm.estado.value.resultado?.titulo)
    }

    @Test
    fun `conflicto 409 deja el mensaje en el formulario`() = runTest {
        coEvery { vinculacion.crearSolicitud(any()) } returns ResultadoEnvio.Conflicto("La solicitud ya fue respondida y no se puede editar")
        vm.iniciar(AperturaFormulario())
        llenarValido()
        vm.enviar()
        assertEquals("La solicitud ya fue respondida y no se puede editar", vm.estado.value.mensajeGeneral)
        assertFalse(vm.estado.value.enviando)
    }
}
