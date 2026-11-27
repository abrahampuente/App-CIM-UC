package cl.uc.cimuce.data.remote.externo

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** El Retrofit propio de Open-Meteo (el mismo de la app) contra la respuesta real guardada como fixture. */
class ClienteOpenMeteoTest {

    private val servidor = MockWebServer()
    private val jsonReal: String = javaClass.getResource("/openmeteo/santiago.json")!!.readText()

    @Before
    fun iniciar() = servidor.start()

    @After
    fun detener() = servidor.shutdown()

    @Test
    fun dadoElClientePropio_cuandoSeConstruye_entoncesUsaHttpsYTimeoutsDe10s() {
        assertTrue(ClienteOpenMeteo.URL_BASE.startsWith("https://"))
        val cliente = ClienteOpenMeteo.okHttp()
        assertEquals(10_000, cliente.connectTimeoutMillis)
        assertEquals(10_000, cliente.readTimeoutMillis)
    }

    @Test
    fun dadaLaRespuestaRealDeOpenMeteo_cuandoSeConsulta_entoncesParseaActualYSerieHoraria() = runTest {
        servidor.enqueue(MockResponse().setHeader("Content-Type", "application/json").setBody(jsonReal))
        val api = ClienteOpenMeteo.crearApi(servidor.url("/").toString())

        val dto = api.pronostico(latitud = -33.45, longitud = -70.67)

        assertEquals(18.8, dto.current.temperatura, 1e-9)
        assertEquals(12, dto.hourly.humedadRelativa.size)
        assertEquals("-33.45", servidor.takeRequest().requestUrl!!.queryParameter("latitude"))
    }
}
