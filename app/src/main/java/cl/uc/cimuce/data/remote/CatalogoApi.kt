package cl.uc.cimuce.data.remote

import cl.uc.cimuce.data.remote.dto.IntegranteDto
import cl.uc.cimuce.data.remote.dto.NovedadDto
import cl.uc.cimuce.data.remote.dto.ProyectoDto
import cl.uc.cimuce.data.remote.dto.ProyectoRequestDto
import cl.uc.cimuce.data.remote.dto.RelacionDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** ms-catalogo (puerto 8081), base /api/v1. */
interface CatalogoApi {

    @GET("api/v1/proyectos")
    suspend fun proyectos(
        @Query("tipo") tipo: String? = null,
        @Query("area") area: String? = null,
        @Query("q") q: String? = null
    ): List<ProyectoDto>

    @GET("api/v1/proyectos/{id}")
    suspend fun proyecto(@Path("id") id: Long): ProyectoDto

    @POST("api/v1/proyectos")
    suspend fun crearProyecto(@Body cuerpo: ProyectoRequestDto): ProyectoDto

    @PUT("api/v1/proyectos/{id}")
    suspend fun actualizarProyecto(@Path("id") id: Long, @Body cuerpo: ProyectoRequestDto): ProyectoDto

    @DELETE("api/v1/proyectos/{id}")
    suspend fun eliminarProyecto(@Path("id") id: Long): Response<Unit>

    @GET("api/v1/proyectos/{id}/integrantes")
    suspend fun integrantesDeProyecto(@Path("id") id: Long): List<IntegranteDto>

    @GET("api/v1/proyectos/recomendados")
    suspend fun recomendados(@Query("perfil") perfil: String): List<ProyectoDto>

    @GET("api/v1/proyectos/qr/{codigoQr}")
    suspend fun proyectoPorQr(@Path("codigoQr") codigoQr: String): ProyectoDto

    @GET("api/v1/integrantes")
    suspend fun integrantes(): List<IntegranteDto>

    @GET("api/v1/integrantes/{id}")
    suspend fun integrante(@Path("id") id: Long): IntegranteDto

    @GET("api/v1/integrantes/{id}/proyectos")
    suspend fun proyectosDeIntegrante(@Path("id") id: Long): List<ProyectoDto>

    /** Todas las relaciones proyecto-integrante con su orden: el refresco completo son 4 GET (no N+1). */
    @GET("api/v1/proyectos-integrantes")
    suspend fun relaciones(): List<RelacionDto>

    @GET("api/v1/novedades")
    suspend fun novedades(): List<NovedadDto>
}
