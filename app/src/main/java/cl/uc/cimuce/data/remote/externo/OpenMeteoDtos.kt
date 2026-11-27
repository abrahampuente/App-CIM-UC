package cl.uc.cimuce.data.remote.externo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * Calcan con la respuesta real de GET /v1/forecast (verificada con curl; copia en
 * app/src/test/resources/openmeteo/santiago.json). Las horas vienen en hora local sin offset
 * ("2026-11-26T23:15") porque se pide timezone=America/Santiago. Los valores horarios pueden ser null.
 */

@Serializable
data class PronosticoDto(
    val latitude: Double,
    val longitude: Double,
    val timezone: String,
    @SerialName("utc_offset_seconds") val utcOffsetSeconds: Int = 0,
    val current: ActualDto,
    val hourly: HorarioDto
)

@Serializable
data class ActualDto(
    val time: String,
    @SerialName("temperature_2m") val temperatura: Double,
    @SerialName("relative_humidity_2m") val humedadRelativa: Double,
    @SerialName("weather_code") val codigoClima: Int
)

@Serializable
data class HorarioDto(
    val time: List<String>,
    @SerialName("temperature_2m") val temperatura: List<Double?> = emptyList(),
    @SerialName("relative_humidity_2m") val humedadRelativa: List<Double?> = emptyList()
)
