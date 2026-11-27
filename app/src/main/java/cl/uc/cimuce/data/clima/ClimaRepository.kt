package cl.uc.cimuce.data.clima

import cl.uc.cimuce.data.remote.ApiError
import cl.uc.cimuce.data.remote.Resultado
import cl.uc.cimuce.data.remote.TipoError
import cl.uc.cimuce.data.remote.externo.OpenMeteoApi
import cl.uc.cimuce.data.remote.externo.PronosticoDto
import cl.uc.cimuce.data.remote.llamar
import cl.uc.cimuce.domain.clima.CalculadoraHumedadMadera
import cl.uc.cimuce.domain.clima.Ciudad
import cl.uc.cimuce.domain.clima.ClimaMadera
import cl.uc.cimuce.domain.clima.CodigosClima
import cl.uc.cimuce.domain.clima.PuntoHorario
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json

/** Condiciones para la madera desde Open-Meteo, con caché propio para trabajar sin conexión. */
interface ClimaRepository {
    /** Ciudad elegida (persiste en clima_prefs). */
    val ciudad: Flow<Ciudad>
    suspend fun cambiarCiudad(ciudad: Ciudad)

    /** Exito con datos frescos o, si falla la red, con el caché marcado como desactualizado. */
    suspend fun obtener(ciudad: Ciudad): Resultado<ClimaMadera>
}

class ClimaRepositoryImpl(
    private val api: OpenMeteoApi,
    private val cache: CacheClima,
    private val json: Json,
    private val reloj: () -> Long = System::currentTimeMillis
) : ClimaRepository {

    override val ciudad: Flow<Ciudad> = cache.ciudad

    override suspend fun cambiarCiudad(ciudad: Ciudad) = cache.guardarCiudad(ciudad)

    override suspend fun obtener(ciudad: Ciudad): Resultado<ClimaMadera> =
        when (val r = llamar(json) { api.pronostico(ciudad.latitud, ciudad.longitud) }) {
            is Resultado.Exito -> {
                val ahora = reloj()
                cache.guardar(ciudad, PronosticoGuardado(json.encodeToString(PronosticoDto.serializer(), r.datos), ahora))
                Resultado.Exito(aClima(ciudad, r.datos, ahora, desactualizado = false))
            }
            is Resultado.Error -> desdeCache(ciudad) ?: Resultado.Error(errorAmigable(r.error))
        }

    private suspend fun desdeCache(ciudad: Ciudad): Resultado<ClimaMadera>? {
        val guardado = cache.leer(ciudad) ?: return null
        val dto = runCatching { json.decodeFromString(PronosticoDto.serializer(), guardado.json) }.getOrNull() ?: return null
        return Resultado.Exito(aClima(ciudad, dto, guardado.descargadoEn, desactualizado = true))
    }

    private fun errorAmigable(error: ApiError): ApiError = when (error.tipo) {
        TipoError.SIN_CONEXION -> error.copy(mensaje = "Sin conexión: aún no hay datos del clima guardados")
        else -> error.copy(tipo = TipoError.SERVIDOR, mensaje = "No pudimos obtener el clima. Intenta nuevamente.")
    }

    private fun aClima(ciudad: Ciudad, dto: PronosticoDto, descargadoEn: Long, desactualizado: Boolean): ClimaMadera {
        val actual = dto.current
        val che = CalculadoraHumedadMadera.calcularCHE(actual.temperatura, actual.humedadRelativa)
        val serie = dto.hourly.time.indices.mapNotNull { i ->
            val humedad = dto.hourly.humedadRelativa.getOrNull(i) ?: return@mapNotNull null
            val temperatura = dto.hourly.temperatura.getOrNull(i) ?: return@mapNotNull null
            PuntoHorario(hora = dto.hourly.time[i].substringAfter('T').take(2), humedad = humedad, temperatura = temperatura)
        }
        return ClimaMadera(
            ciudad = ciudad,
            temperatura = actual.temperatura,
            humedad = actual.humedadRelativa,
            che = che,
            clasificacion = CalculadoraHumedadMadera.clasificar(che),
            condicion = CodigosClima.describir(actual.codigoClima),
            serieHoraria = serie,
            actualizadoEn = descargadoEn,
            desactualizado = desactualizado
        )
    }
}
