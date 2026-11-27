package cl.uc.cimuce.data.sync

import cl.uc.cimuce.data.local.entity.EstadoSyncSolicitud
import cl.uc.cimuce.data.model.DatosSolicitud
import cl.uc.cimuce.data.model.PerfilUsuario
import cl.uc.cimuce.data.prefs.PreferenciasRepository
import cl.uc.cimuce.data.remote.ClienteRed
import cl.uc.cimuce.data.remote.VinculacionApi
import io.mockk.coEvery
import io.mockk.justRun
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Verificación de punta a punta de la idempotencia (A2) con el código real de la app y el ms-vinculacion real
 * (localhost:8082, por ejemplo con docker compose). Un proxy reenvía el primer POST al backend, que lo guarda,
 * y luego "pierde" la respuesta: la app recibe un timeout y reintenta. No debe quedar ningún duplicado.
 * Si el backend no está levantado, el test se omite (no falla).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class IdempotenciaBackendRealTest {

    private val backend = "http://localhost:8082"
    private val directo = OkHttpClient.Builder().readTimeout(10, TimeUnit.SECONDS).build()
    private val proxy = MockWebServer()
    private val postsReenviados = AtomicInteger()
    private val dispositivo = UUID.randomUUID().toString()

    @Before
    fun preparar() {
        val disponible = runCatching {
            directo.newCall(Request.Builder().url("$backend/actuator/health").build()).execute().use { it.isSuccessful }
        }.getOrDefault(false)
        assumeTrue("ms-vinculacion no está levantado en $backend", disponible)

        proxy.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val cuerpo = request.body.readUtf8()
                val esPost = request.method == "POST" && request.path!!.startsWith("/api/v1/solicitudes")
                val numeroPost = if (esPost) postsReenviados.incrementAndGet() else 0
                val reenvio = Request.Builder().url(backend + request.path)
                    .method(request.method!!, if (request.method == "GET" || request.method == "DELETE") null
                    else cuerpo.toRequestBody("application/json".toMediaType()))
                    .build()
                val respuesta = directo.newCall(reenvio).execute()
                if (numeroPost == 1) {
                    respuesta.close()
                    return MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE) // el servidor guardó; la respuesta se pierde
                }
                return respuesta.use {
                    MockResponse().setResponseCode(it.code).setHeader("Content-Type", "application/json")
                        .setBody(it.body?.string().orEmpty())
                }
            }
        }
        proxy.start()
    }

    @After
    fun cerrar() = proxy.shutdown()

    @Test
    fun dadoUnTimeoutDespuesDeQueElBackendRealGuardo_cuandoLaAppReintenta_entoncesQuedaUnaSolaSolicitud() = runTest {
        // 8 s: más que la latencia de un backend recién levantado (para que las respuestas normales lleguen) y
        // lo que tarda en cortarse la respuesta "perdida" del primer POST.
        val clienteCorto = OkHttpClient.Builder().readTimeout(8, TimeUnit.SECONDS).build()
        val api = ClienteRed.retrofit(proxy.url("/").toString(), clienteCorto).create(VinculacionApi::class.java)
        val preferencias = mockk<PreferenciasRepository>()
        coEvery { preferencias.dispositivoId() } returns dispositivo
        val programador = mockk<ProgramadorSincronizacion>()
        justRun { programador.programar() }
        val solicitudes = FakeSolicitudDao()
        val repo = VinculacionRepositoryImpl(
            api = api, solicitudDao = solicitudes, favoritoDao = FakeFavoritoDao(), escaneoDao = FakeEscaneoDao(),
            preferencias = preferencias, transaccion = SinTransaccion, programador = programador,
            json = ClienteRed.json, scope = TestScope(UnconfinedTestDispatcher())
        )

        val primero = repo.crearSolicitud(
            DatosSolicitud("Prueba Timeout", "Org Sintetica", "timeout@ejemplo.cl", PerfilUsuario.ACADEMIA,
                "Prueba de idempotencia de punta a punta")
        )
        assertTrue("con el timeout queda pendiente", primero is ResultadoEnvio.Pendiente)

        repo.sincronizar() // reintento (WorkManager o la próxima pasada)

        assertEquals("se reenviaron dos POST al backend", 2, postsReenviados.get())
        val fila = solicitudes.filas.value.values.single()
        assertEquals(EstadoSyncSolicitud.SINCRONIZADO, fila.estadoSync)
        val enServidor = directo.newCall(Request.Builder().url("$backend/api/v1/solicitudes?dispositivoId=$dispositivo").build())
            .execute().use { Json.parseToJsonElement(it.body!!.string()).jsonArray }
        assertEquals("el backend tiene una sola solicitud", 1, enServidor.size)
        // Limpieza: no dejar la solicitud de prueba en la base.
        directo.newCall(Request.Builder().url("$backend/api/v1/solicitudes/${fila.remoteId}").delete().build()).execute().close()
    }
}
