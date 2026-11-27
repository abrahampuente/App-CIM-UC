package cl.uc.cimuce.data.remote

import cl.uc.cimuce.data.remote.dto.EscaneoDto
import cl.uc.cimuce.data.remote.dto.EscaneoRequestDto
import cl.uc.cimuce.data.remote.dto.EstadoRequestDto
import cl.uc.cimuce.data.remote.dto.FavoritoDto
import cl.uc.cimuce.data.remote.dto.FavoritoRequestDto
import cl.uc.cimuce.data.remote.dto.SolicitudDto
import cl.uc.cimuce.data.remote.dto.SolicitudRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** ms-vinculacion (puerto 8082), base /api/v1. Se usa por completo en la Fase 4. */
interface VinculacionApi {

    @POST("api/v1/solicitudes")
    suspend fun crearSolicitud(@Body cuerpo: SolicitudRequestDto): SolicitudDto

    @GET("api/v1/solicitudes")
    suspend fun solicitudes(@Query("dispositivoId") dispositivoId: String): List<SolicitudDto>

    @GET("api/v1/solicitudes/{id}")
    suspend fun solicitud(@Path("id") id: Long): SolicitudDto

    @PUT("api/v1/solicitudes/{id}")
    suspend fun actualizarSolicitud(@Path("id") id: Long, @Body cuerpo: SolicitudRequestDto): SolicitudDto

    @PATCH("api/v1/solicitudes/{id}/estado")
    suspend fun cambiarEstadoSolicitud(@Path("id") id: Long, @Body cuerpo: EstadoRequestDto): SolicitudDto

    @DELETE("api/v1/solicitudes/{id}")
    suspend fun eliminarSolicitud(@Path("id") id: Long): Response<Unit>

    @GET("api/v1/favoritos")
    suspend fun favoritos(@Query("dispositivoId") dispositivoId: String): List<FavoritoDto>

    @POST("api/v1/favoritos")
    suspend fun agregarFavorito(@Body cuerpo: FavoritoRequestDto): FavoritoDto

    @GET("api/v1/favoritos/{dispositivoId}/{idProyecto}")
    suspend fun favorito(@Path("dispositivoId") dispositivoId: String, @Path("idProyecto") idProyecto: Long): FavoritoDto

    @DELETE("api/v1/favoritos/{dispositivoId}/{idProyecto}")
    suspend fun eliminarFavorito(
        @Path("dispositivoId") dispositivoId: String,
        @Path("idProyecto") idProyecto: Long
    ): Response<Unit>

    @POST("api/v1/escaneos")
    suspend fun registrarEscaneo(@Body cuerpo: EscaneoRequestDto): EscaneoDto

    @GET("api/v1/escaneos")
    suspend fun escaneos(@Query("dispositivoId") dispositivoId: String): List<EscaneoDto>

    @GET("api/v1/escaneos/{id}")
    suspend fun escaneo(@Path("id") id: Long): EscaneoDto
}
