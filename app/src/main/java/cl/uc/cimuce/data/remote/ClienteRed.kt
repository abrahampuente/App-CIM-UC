package cl.uc.cimuce.data.remote

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/** Construcción de OkHttp/Retrofit compartida por ambas APIs. */
object ClienteRed {

    /** Tolerante a campos nuevos del backend; no envía nulls (p. ej. estado omitido en PUT). */
    val json: Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    /*
     * Timeouts coherentes con el peor caso del backend (Fase 7): ms-vinculacion puede esperar hasta 5 s por una
     * conexión del pool (Hikari connection-timeout) + 3 s de conexión y 3 s de lectura hacia ms-catalogo ≈ 11 s.
     * La lectura de la app (15 s) queda por encima de eso, para no abandonar una escritura que el servidor sí
     * completa (y reenviarla después como duplicado); el tope total de la llamada es 20 s.
     */
    const val CONNECT_TIMEOUT_S = 5L
    const val READ_TIMEOUT_S = 15L
    const val CALL_TIMEOUT_S = 20L

    fun okHttp(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(CONNECT_TIMEOUT_S, TimeUnit.SECONDS)
        .readTimeout(READ_TIMEOUT_S, TimeUnit.SECONDS)
        .writeTimeout(READ_TIMEOUT_S, TimeUnit.SECONDS)
        .callTimeout(CALL_TIMEOUT_S, TimeUnit.SECONDS)
        .apply { interceptoresDeDepuracion().forEach(::addInterceptor) }
        .build()

    fun retrofit(baseUrl: String, cliente: OkHttpClient): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(cliente)
        .addConverterFactory(json.asConverterFactory("application/json; charset=utf-8".toMediaType()))
        .build()
}
