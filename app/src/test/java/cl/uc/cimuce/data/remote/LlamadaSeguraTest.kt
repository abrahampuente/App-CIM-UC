package cl.uc.cimuce.data.remote

import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class LlamadaSeguraTest {

    private val json = ClienteRed.json
    private val tipoJson = "application/json".toMediaType()

    private fun http(codigo: Int, cuerpo: String): HttpException =
        HttpException(Response.error<Any>(codigo, cuerpo.toResponseBody(tipoJson)))

    @Test
    fun `exito`() = runTest {
        assertEquals(Resultado.Exito(7), llamar(json) { 7 })
    }

    @Test
    fun `400 con campos se traduce a VALIDACION`() = runTest {
        val cuerpo = """{"timestamp":"2026-11-27T00:00:00Z","status":400,"error":"Bad Request",
            "mensaje":"La solicitud tiene campos inválidos","campos":{"email":"debe ser un email válido"}}"""
        val error = (llamar<Unit>(json) { throw http(400, cuerpo) } as Resultado.Error).error
        assertEquals(TipoError.VALIDACION, error.tipo)
        assertEquals("La solicitud tiene campos inválidos", error.mensaje)
        assertEquals(mapOf("email" to "debe ser un email válido"), error.campos)
        assertEquals(400, error.status)
    }

    @Test
    fun `404 409 y 503 se clasifican`() = runTest {
        assertEquals(TipoError.NO_ENCONTRADO, (llamar<Unit>(json) { throw http(404, "{}") } as Resultado.Error).error.tipo)
        assertEquals(TipoError.CONFLICTO, (llamar<Unit>(json) { throw http(409, """{"mensaje":"duplicado"}""") } as Resultado.Error).error.tipo)
        val noDisponible = (llamar<Unit>(json) { throw http(503, """{"mensaje":"Servicio de catálogo no disponible"}""") } as Resultado.Error).error
        assertEquals(TipoError.SERVIDOR, noDisponible.tipo)
        assertEquals("Servicio de catálogo no disponible", noDisponible.mensaje)
    }

    @Test
    fun `cuerpo no JSON usa un mensaje amigable`() = runTest {
        val error = (llamar<Unit>(json) { throw http(502, "<html>Bad gateway</html>") } as Resultado.Error).error
        assertEquals(TipoError.SERVIDOR, error.tipo)
        assertEquals(MENSAJE_SERVIDOR, error.mensaje)
    }

    @Test
    fun `IOException es SIN_CONEXION`() = runTest {
        val error = (llamar<Unit>(json) { throw IOException("Failed to connect") } as Resultado.Error).error
        assertEquals(TipoError.SIN_CONEXION, error.tipo)
        assertEquals(MENSAJE_SIN_CONEXION, error.mensaje)
    }

    @Test
    fun `DELETE no exitoso es error`() = runTest {
        val r = llamarSinCuerpo(json) { Response.error(404, """{"mensaje":"No existe"}""".toResponseBody(tipoJson)) }
        assertEquals(TipoError.NO_ENCONTRADO, (r as Resultado.Error).error.tipo)
        assertEquals(Resultado.Exito(Unit), llamarSinCuerpo(json) { Response.success(204, Unit) })
    }
}
