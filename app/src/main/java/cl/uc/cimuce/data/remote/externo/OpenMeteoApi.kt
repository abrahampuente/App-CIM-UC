package cl.uc.cimuce.data.remote.externo

import retrofit2.http.GET
import retrofit2.http.Query

/**
 * API externa Open-Meteo (https://open-meteo.com, sin API key). Totalmente independiente de los
 * microservicios propios: su propio Retrofit, OkHttp, Json y caché (ver ClienteOpenMeteo y CacheClima).
 */
interface OpenMeteoApi {

    @GET("v1/forecast")
    suspend fun pronostico(
        @Query("latitude") latitud: Double,
        @Query("longitude") longitud: Double,
        @Query("current") actual: String = VARIABLES_ACTUALES,
        @Query("hourly") horario: String = VARIABLES_HORARIAS,
        @Query("forecast_hours") horas: Int = HORAS_PRONOSTICO,
        @Query("timezone") zonaHoraria: String = ZONA_HORARIA
    ): PronosticoDto

    companion object {
        const val VARIABLES_ACTUALES = "temperature_2m,relative_humidity_2m,weather_code"
        const val VARIABLES_HORARIAS = "relative_humidity_2m,temperature_2m"
        const val HORAS_PRONOSTICO = 12
        const val ZONA_HORARIA = "America/Santiago"
    }
}
