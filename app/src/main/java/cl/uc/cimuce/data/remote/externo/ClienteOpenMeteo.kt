package cl.uc.cimuce.data.remote.externo

import cl.uc.cimuce.data.remote.interceptoresDeDepuracion
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Retrofit + OkHttp propios para Open-Meteo: no comparte cliente, timeouts ni Json con los microservicios,
 * así una falla o lentitud de uno no afecta al otro. Es HTTPS: no necesita network_security_config.
 */
object ClienteOpenMeteo {

    const val URL_BASE = "https://api.open-meteo.com/"
    const val TIMEOUT_S = 10L

    val json: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    fun okHttp(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(TIMEOUT_S, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_S, TimeUnit.SECONDS)
        .writeTimeout(TIMEOUT_S, TimeUnit.SECONDS)
        .apply { interceptoresDeDepuracion().forEach(::addInterceptor) }
        .build()

    /** [urlBase] solo cambia en los tests (MockWebServer). */
    fun crearApi(urlBase: String = URL_BASE, cliente: OkHttpClient = okHttp()): OpenMeteoApi {
        return Retrofit.Builder()
            .baseUrl(urlBase)
            .client(cliente)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(OpenMeteoApi::class.java)
    }
}
