package cl.uc.cimuce.data.remote

import cl.uc.cimuce.data.remote.dto.SolicitudRequestDto
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Configuración real de OkHttp + Retrofit + kotlinx.serialization contra un servidor local (MockWebServer):
 * timeouts coherentes con el backend, tolerancia a campos nuevos y formato del cuerpo enviado.
 */
class ClienteRedTest {

    private val servidor = MockWebServer()
    private lateinit var catalogo: CatalogoApi
    private lateinit var vinculacion: VinculacionApi

    @Before
    fun iniciar() {
        servidor.start()
        val cliente = ClienteRed.okHttp()
        catalogo = ClienteRed.retrofit(servidor.url("/").toString(), cliente).create(CatalogoApi::class.java)
        vinculacion = ClienteRed.retrofit(servidor.url("/").toString(), cliente).create(VinculacionApi::class.java)
    }

    @After
    fun detener() = servidor.shutdown()

    private fun json(cuerpo: String, codigo: Int = 200) =
        MockResponse().setResponseCode(codigo).setHeader("Content-Type", "application/json").setBody(cuerpo)

    @Test
    fun dadoElClienteDeLaApp_cuandoSeConstruye_entoncesSusTimeoutsSuperanElPeorCasoDelServidor() {
        val cliente = ClienteRed.okHttp()
        assertEquals(5_000, cliente.connectTimeoutMillis)
        assertEquals(15_000, cliente.readTimeoutMillis)
        assertEquals(15_000, cliente.writeTimeoutMillis)
        assertEquals(20_000, cliente.callTimeoutMillis)
        // Peor caso de ms-vinculacion: 5 s esperando conexión del pool + 3 s + 3 s hacia ms-catalogo.
        assertTrue(cliente.readTimeoutMillis > (5 + 3 + 3) * 1_000)
        assertTrue("en debug se registra cada request", cliente.interceptors.isNotEmpty())
    }

    @Test
    fun dadoUnProyectoConCamposNuevosDelBackend_cuandoSeParsea_entoncesLosIgnoraSinFallar() = runTest {
        servidor.enqueue(
            json(
                """[{"idProyecto":1,"titulo":"T","descripcionBreve":"B","descripcionDetallada":"D","tipoContenido":"PROYECTO",
                   "areaTematica":"Sustentabilidad","anoEjecucion":2025,"estadoProyecto":"En curso","imagenKey":"img_madera_1",
                   "codigoQr":null,"perfilesAfines":["EMPRESA"],"campoQueLaAppNoConoce":{"x":1}}]"""
            )
        )

        val r = llamar(ClienteRed.json) { catalogo.proyectos(tipo = "PROYECTO") }

        val lista = (r as Resultado.Exito).datos
        assertEquals(1L, lista.single().idProyecto)
        assertEquals(null, lista.single().codigoQr)
        val pedido = servidor.takeRequest()
        assertEquals("/api/v1/proyectos?tipo=PROYECTO", pedido.path)
    }

    @Test
    fun dadaUnaSolicitudSinEstado_cuandoSeEnvia_entoncesElJsonNoIncluyeEstadoNiNulos() = runTest {
        servidor.enqueue(
            json(
                """{"idSolicitud":9,"nombre":"Ana","organizacion":"Org","email":"ana@ejemplo.cl","perfil":"ACADEMIA",
                   "mensaje":"Hola","idProyecto":null,"estado":"PENDIENTE","dispositivoId":"d",
                   "fechaCreacion":"2026-11-27T01:00:00Z","fechaActualizacion":"2026-11-27T01:00:00Z"}""",
                201
            )
        )

        val r = llamar(ClienteRed.json) {
            vinculacion.crearSolicitud(SolicitudRequestDto("Ana", "Org", "ana@ejemplo.cl", "ACADEMIA", "Hola", null, null, "d"))
        }

        assertEquals(9L, (r as Resultado.Exito).datos.idSolicitud)
        val pedido = servidor.takeRequest()
        val cuerpo = pedido.body.readUtf8()
        assertEquals("POST", pedido.method)
        assertTrue(pedido.getHeader("Content-Type")!!.startsWith("application/json"))
        assertFalse("estado null no se envía (el backend conserva el actual)", cuerpo.contains("estado"))
        assertFalse(cuerpo.contains("idProyecto"))
        assertTrue(cuerpo.contains("\"dispositivoId\":\"d\""))
    }

    @Test
    fun dadoUnErrorUniformeDelBackend_cuandoLlegaUn400_entoncesSeConservanMensajeYCampos() = runTest {
        servidor.enqueue(
            json(
                """{"timestamp":"2026-11-27T00:19:05-03:00","status":400,"error":"Bad Request",
                   "mensaje":"La solicitud tiene campos inválidos","campos":{"email":"debe ser un email válido"}}""",
                400
            )
        )

        val r = llamar(ClienteRed.json) { vinculacion.solicitudes("d") }

        val error = (r as Resultado.Error).error
        assertEquals(TipoError.VALIDACION, error.tipo)
        assertEquals("La solicitud tiene campos inválidos", error.mensaje)
        assertEquals(mapOf("email" to "debe ser un email válido"), error.campos)
        assertEquals(400, error.status)
    }

    @Test
    fun dadoUnDeleteExitoso_cuandoResponde204_entoncesEsExito() = runTest {
        servidor.enqueue(MockResponse().setResponseCode(204))
        val r = llamarSinCuerpo(ClienteRed.json) { vinculacion.eliminarFavorito("d", 3) }
        assertEquals(Resultado.Exito(Unit), r)
        assertEquals("/api/v1/favoritos/d/3", servidor.takeRequest().path)
    }

    @Test
    fun dadoUnJsonInvalido_cuandoSeParsea_entoncesErrorDeServidorSinCaerse() = runTest {
        servidor.enqueue(json("""{"no":"es una lista"}"""))
        val r = llamar(ClienteRed.json) { catalogo.novedades() }
        assertEquals(TipoError.SERVIDOR, (r as Resultado.Error).error.tipo)
    }
}
