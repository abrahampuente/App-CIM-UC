package cl.uc.cimuce.data.clima

import cl.uc.cimuce.data.remote.Resultado
import cl.uc.cimuce.data.remote.TipoError
import cl.uc.cimuce.data.remote.externo.ClienteOpenMeteo
import cl.uc.cimuce.data.remote.externo.OpenMeteoApi
import cl.uc.cimuce.domain.clima.CalculadoraHumedadMadera
import cl.uc.cimuce.domain.clima.Ciudad
import cl.uc.cimuce.domain.clima.ClasificacionCHE
import cl.uc.cimuce.domain.clima.IconoClima
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.IOException

/** Caché en memoria con la misma interfaz que el DataStore clima_prefs. */
class FakeCacheClima : CacheClima {
    val pronosticos = mutableMapOf<Ciudad, PronosticoGuardado>()
    override val ciudad = MutableStateFlow(Ciudad.SANTIAGO)
    override suspend fun guardarCiudad(ciudad: Ciudad) { this.ciudad.value = ciudad }
    override suspend fun guardar(ciudad: Ciudad, pronostico: PronosticoGuardado) { pronosticos[ciudad] = pronostico }
    override suspend fun leer(ciudad: Ciudad) = pronosticos[ciudad]
}

class ClimaRepositoryImplTest {

    private val servidor = MockWebServer()
    private val cache = FakeCacheClima()
    private val jsonReal: String = javaClass.getResource("/openmeteo/santiago.json")!!.readText()

    private fun apiContra(servidor: MockWebServer): OpenMeteoApi = Retrofit.Builder()
        .baseUrl(servidor.url("/"))
        .client(OkHttpClient())
        .addConverterFactory(ClienteOpenMeteo.json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(OpenMeteoApi::class.java)

    private fun repo(api: OpenMeteoApi, ahora: Long = 1_700_000_000_000L) =
        ClimaRepositoryImpl(api, cache, ClienteOpenMeteo.json, reloj = { ahora })

    @Before
    fun iniciar() = servidor.start()

    @After
    fun detener() = servidor.shutdown()

    @Test
    fun `exito - parsea la respuesta real de Open-Meteo, calcula el CHE y la guarda en cache`() = runTest {
        servidor.enqueue(MockResponse().setBody(jsonReal).setHeader("Content-Type", "application/json"))

        val clima = (repo(apiContra(servidor)).obtener(Ciudad.SANTIAGO) as Resultado.Exito).datos

        val pedido = servidor.takeRequest().requestUrl!!
        assertEquals("/v1/forecast", pedido.encodedPath)
        assertEquals("-33.45", pedido.queryParameter("latitude"))
        assertEquals("-70.67", pedido.queryParameter("longitude"))
        assertEquals("temperature_2m,relative_humidity_2m,weather_code", pedido.queryParameter("current"))
        assertEquals("relative_humidity_2m,temperature_2m", pedido.queryParameter("hourly"))
        assertEquals("12", pedido.queryParameter("forecast_hours"))
        assertEquals("America/Santiago", pedido.queryParameter("timezone"))

        assertEquals(18.8, clima.temperatura, 1e-9)
        assertEquals(71.0, clima.humedad, 1e-9)
        assertEquals(CalculadoraHumedadMadera.calcularCHE(18.8, 71.0), clima.che, 1e-9)
        assertEquals(ClasificacionCHE.MODERADO, clima.clasificacion) // ≈ 13,4 %
        assertEquals(IconoClima.DESPEJADO, clima.condicion.icono)
        assertEquals(12, clima.serieHoraria.size)
        assertEquals("23", clima.serieHoraria.first().hora)
        assertEquals("10", clima.serieHoraria.last().hora)
        assertEquals(90.0, clima.serieHoraria[8].humedad, 1e-9)
        assertFalse(clima.desactualizado)
        assertEquals(1_700_000_000_000L, cache.pronosticos.getValue(Ciudad.SANTIAGO).descargadoEn)
    }

    @Test
    fun `sin conexion con cache - devuelve lo guardado marcado como desactualizado`() = runTest {
        servidor.enqueue(MockResponse().setBody(jsonReal))
        repo(apiContra(servidor), ahora = 111L).obtener(Ciudad.SANTIAGO) // llena el caché
        val sinRed = mockk<OpenMeteoApi> { coEvery { pronostico(any(), any(), any(), any(), any(), any()) } throws IOException("sin red") }

        val clima = (repo(sinRed, ahora = 999L).obtener(Ciudad.SANTIAGO) as Resultado.Exito).datos

        assertTrue(clima.desactualizado)
        assertEquals(111L, clima.actualizadoEn)
        assertEquals(18.8, clima.temperatura, 1e-9)
    }

    @Test
    fun `sin conexion sin cache - error amigable`() = runTest {
        val sinRed = mockk<OpenMeteoApi> { coEvery { pronostico(any(), any(), any(), any(), any(), any()) } throws IOException() }

        val error = (repo(sinRed).obtener(Ciudad.VALDIVIA) as Resultado.Error).error

        assertEquals(TipoError.SIN_CONEXION, error.tipo)
        assertEquals("Sin conexión: aún no hay datos del clima guardados", error.mensaje)
    }

    @Test
    fun `JSON inesperado - error amigable y nada en cache`() = runTest {
        servidor.enqueue(MockResponse().setBody("""{"latitude": -33.4, "inesperado": true}"""))

        val error = (repo(apiContra(servidor)).obtener(Ciudad.SANTIAGO) as Resultado.Error).error

        assertEquals(TipoError.SERVIDOR, error.tipo)
        assertEquals("No pudimos obtener el clima. Intenta nuevamente.", error.mensaje)
        assertNull(cache.pronosticos[Ciudad.SANTIAGO])
    }

    @Test
    fun `error 400 de Open-Meteo con cache de la ciudad - usa el cache`() = runTest {
        servidor.enqueue(MockResponse().setBody(jsonReal))
        repo(apiContra(servidor)).obtener(Ciudad.TEMUCO)
        servidor.enqueue(MockResponse().setResponseCode(400).setBody("""{"error":true,"reason":"Invalid value"}"""))

        val clima = (repo(apiContra(servidor)).obtener(Ciudad.TEMUCO) as Resultado.Exito).datos

        assertTrue(clima.desactualizado)
        assertEquals(Ciudad.TEMUCO, clima.ciudad)
    }

    @Test
    fun `el cache es por ciudad`() = runTest {
        servidor.enqueue(MockResponse().setBody(jsonReal))
        repo(apiContra(servidor)).obtener(Ciudad.SANTIAGO)
        val sinRed = mockk<OpenMeteoApi> { coEvery { pronostico(any(), any(), any(), any(), any(), any()) } throws IOException() }

        assertTrue(repo(sinRed).obtener(Ciudad.CONCEPCION) is Resultado.Error)
        assertNotNull(cache.pronosticos[Ciudad.SANTIAGO])
    }

    @Test
    fun `la ciudad elegida persiste en el cache`() = runTest {
        val r = repo(apiContra(servidor))
        r.cambiarCiudad(Ciudad.VALDIVIA)
        assertEquals(Ciudad.VALDIVIA, r.ciudad.first())
    }
}
