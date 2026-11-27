package cl.uc.cimuce.data.sync

import cl.uc.cimuce.data.local.entity.EscaneoEntity
import cl.uc.cimuce.data.local.entity.EstadoSyncEscaneo
import cl.uc.cimuce.data.local.entity.EstadoSyncFavorito
import cl.uc.cimuce.data.local.entity.EstadoSyncSolicitud
import cl.uc.cimuce.data.local.entity.FavoritoEntity
import cl.uc.cimuce.data.local.entity.SolicitudEntity
import cl.uc.cimuce.data.model.DatosSolicitud
import cl.uc.cimuce.data.model.EstadoSolicitud
import cl.uc.cimuce.data.model.PerfilUsuario
import cl.uc.cimuce.data.prefs.PreferenciasRepository
import cl.uc.cimuce.data.remote.ClienteRed
import cl.uc.cimuce.data.remote.Resultado
import cl.uc.cimuce.data.remote.TipoError
import cl.uc.cimuce.data.remote.VinculacionApi
import cl.uc.cimuce.data.remote.dto.EscaneoDto
import cl.uc.cimuce.data.remote.dto.FavoritoDto
import cl.uc.cimuce.data.remote.dto.SolicitudDto
import cl.uc.cimuce.data.remote.dto.SolicitudRequestDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class VinculacionRepositoryImplTest {

    private val D = "3f2b8c1e-9a4d-4e7b-8c21-5d6f7a8b9c0d"
    private val api = mockk<VinculacionApi>()
    private val preferencias = mockk<PreferenciasRepository>()
    private val programador = mockk<ProgramadorSincronizacion>()
    private val solicitudes = FakeSolicitudDao()
    private val favoritos = FakeFavoritoDao()
    private val escaneos = FakeEscaneoDao()
    private val scope = TestScope(UnconfinedTestDispatcher())

    private val repo = VinculacionRepositoryImpl(
        api = api,
        solicitudDao = solicitudes,
        favoritoDao = favoritos,
        escaneoDao = escaneos,
        preferencias = preferencias,
        transaccion = SinTransaccion,
        programador = programador,
        json = ClienteRed.json,
        scope = scope,
        reloj = { 1_000L }
    )

    private val datos = DatosSolicitud(
        nombre = " Camila Fuentes ",
        organizacion = "Constructora Ñuble Sur",
        email = "Camila@Ejemplo.cl",
        perfil = PerfilUsuario.EMPRESA,
        mensaje = "Nos interesa conocer los ensayos de CLT.",
        idProyecto = 1
    )

    private fun dto(id: Long, estado: String = "PENDIENTE", mensaje: String = "Nos interesa conocer los ensayos de CLT.") = SolicitudDto(
        idSolicitud = id, nombre = "Camila Fuentes", organizacion = "Constructora Ñuble Sur", email = "camila@ejemplo.cl",
        perfil = "EMPRESA", mensaje = mensaje, idProyecto = 1, estado = estado, dispositivoId = D,
        fechaCreacion = "2026-11-27T01:00:00Z", fechaActualizacion = "2026-11-27T01:00:00Z"
    )

    private fun http(codigo: Int, cuerpo: String = "{}") =
        HttpException(Response.error<Any>(codigo, cuerpo.toResponseBody("application/json".toMediaType())))

    private fun entidad(localId: Long, remoteId: Long?, sync: EstadoSyncSolicitud, estado: EstadoSolicitud = EstadoSolicitud.PENDIENTE) =
        SolicitudEntity(
            localId = localId, remoteId = remoteId, nombre = "Camila Fuentes", organizacion = "Constructora Ñuble Sur",
            email = "camila@ejemplo.cl", perfil = PerfilUsuario.EMPRESA, mensaje = "Mensaje local editado", idProyecto = 1,
            estado = estado, dispositivoId = D, fechaCreacion = 1, fechaActualizacion = 1, estadoSync = sync
        )

    @Before
    fun preparar() {
        coEvery { preferencias.dispositivoId() } returns D
        justRun { programador.programar() }
        coEvery { api.solicitudes(D) } returns emptyList()
        coEvery { api.favoritos(D) } returns emptyList()
        coEvery { api.escaneos(D) } returns emptyList()
    }

    // ---------------------------------------------------------------- solicitudes: push

    @Test
    fun `crear online - Room primero, POST sin estado y queda SINCRONIZADA sin duplicarse en el pull`() = runTest {
        val cuerpo = slot<SolicitudRequestDto>()
        coEvery { api.crearSolicitud(capture(cuerpo)) } returns dto(10)
        coEvery { api.solicitudes(D) } returns listOf(dto(10))

        val r = repo.crearSolicitud(datos)

        assertTrue(r is ResultadoEnvio.Enviada)
        assertNull("el estado no se envía al crear", cuerpo.captured.estado)
        assertEquals("Camila Fuentes", cuerpo.captured.nombre) // sin espacios
        assertEquals("camila@ejemplo.cl", cuerpo.captured.email)
        assertEquals(D, cuerpo.captured.dispositivoId)
        val filas = solicitudes.filas.value.values
        assertEquals(1, filas.size)
        assertEquals(10L, filas.single().remoteId)
        assertEquals(EstadoSyncSolicitud.SINCRONIZADO, filas.single().estadoSync)
        verify(exactly = 0) { programador.programar() }
    }

    @Test
    fun `crear sin conexion - queda PENDIENTE_CREAR, no hace pull y programa WorkManager`() = runTest {
        coEvery { api.crearSolicitud(any()) } throws IOException("sin red")

        val r = repo.crearSolicitud(datos)

        assertTrue(r is ResultadoEnvio.Pendiente)
        assertEquals(EstadoSyncSolicitud.PENDIENTE_CREAR, solicitudes.filas.value.values.single().estadoSync)
        coVerify(exactly = 0) { api.solicitudes(any()) }
        verify { programador.programar() }
        assertEquals(TipoError.SIN_CONEXION, repo.estado.value.ultimoError?.tipo)
    }

    @Test
    fun `400 - el registro queda con el error visible y no se reintenta solo`() = runTest {
        coEvery { api.crearSolicitud(any()) } throws http(
            400, """{"status":400,"mensaje":"La solicitud tiene campos inválidos","campos":{"email":"debe ser un email válido"}}"""
        )

        val r = repo.crearSolicitud(datos) as ResultadoEnvio.Rechazada
        repo.sincronizar()

        assertEquals("La solicitud tiene campos inválidos", r.mensaje)
        assertEquals(mapOf("email" to "debe ser un email válido"), r.campos)
        val fila = solicitudes.filas.value.values.single()
        assertEquals("La solicitud tiene campos inválidos", fila.errorSync)
        assertEquals(EstadoSyncSolicitud.PENDIENTE_CREAR, fila.estadoSync)
        coVerify(exactly = 1) { api.crearSolicitud(any()) }
        val visible = repo.solicitudes.first().single()
        assertEquals("La solicitud tiene campos inválidos", visible.errorSync)
    }

    @Test
    fun `404 por proyecto inexistente se muestra en el campo idProyecto`() = runTest {
        coEvery { api.crearSolicitud(any()) } throws http(404, """{"mensaje":"No existe el proyecto 1 en el catálogo"}""")

        val r = repo.crearSolicitud(datos) as ResultadoEnvio.Rechazada

        assertEquals(mapOf("idProyecto" to "No existe el proyecto 1 en el catálogo"), r.campos)
    }

    @Test
    fun `503 - catalogo caido, queda pendiente pero igual se hace el pull`() = runTest {
        coEvery { api.crearSolicitud(any()) } throws http(503, """{"mensaje":"Servicio de catálogo no disponible"}""")

        val r = repo.crearSolicitud(datos)

        assertTrue(r is ResultadoEnvio.Pendiente)
        coVerify { api.solicitudes(D) }
        verify { programador.programar() }
        assertEquals(TipoError.SERVIDOR, (repo.sincronizar() as Resultado.Error).error.tipo)
    }

    @Test
    fun `editar una RESPONDIDA - 409 revierte al valor del servidor y avisa`() = runTest {
        solicitudes.insertar(entidad(1, remoteId = 7, sync = EstadoSyncSolicitud.SINCRONIZADO))
        coEvery { api.actualizarSolicitud(7, any()) } throws http(409, """{"mensaje":"La solicitud 7 ya fue RESPONDIDA y no se puede editar"}""")
        coEvery { api.solicitud(7) } returns dto(7, estado = "RESPONDIDA", mensaje = "Mensaje del servidor")
        coEvery { api.solicitudes(D) } returns listOf(dto(7, estado = "RESPONDIDA", mensaje = "Mensaje del servidor"))
        val avisos = mutableListOf<String>()
        val recolector = scope.launch { repo.avisos.collect { avisos += it } }

        val r = repo.actualizarSolicitud(1, datos.copy(mensaje = "Quiero cambiar el mensaje"))

        assertTrue(r is ResultadoEnvio.Conflicto)
        val fila = solicitudes.filas.value.getValue(1)
        assertEquals("Mensaje del servidor", fila.mensaje)
        assertEquals(EstadoSolicitud.RESPONDIDA, fila.estado)
        assertEquals(EstadoSyncSolicitud.SINCRONIZADO, fila.estadoSync)
        assertTrue(avisos.single().contains("ya fue RESPONDIDA"))
        recolector.cancel()
    }

    @Test
    fun `editar una ya sincronizada como RESPONDIDA no hace request`() = runTest {
        solicitudes.insertar(entidad(1, 7, EstadoSyncSolicitud.SINCRONIZADO, EstadoSolicitud.RESPONDIDA))
        assertTrue(repo.actualizarSolicitud(1, datos) is ResultadoEnvio.Conflicto)
        coVerify(exactly = 0) { api.actualizarSolicitud(any(), any()) }
    }

    @Test
    fun `editar una pendiente de crear sigue siendo creacion`() = runTest {
        solicitudes.insertar(entidad(1, null, EstadoSyncSolicitud.PENDIENTE_CREAR).copy(errorSync = "x"))
        coEvery { api.crearSolicitud(any()) } throws IOException()

        repo.actualizarSolicitud(1, datos)

        val fila = solicitudes.filas.value.getValue(1)
        assertEquals(EstadoSyncSolicitud.PENDIENTE_CREAR, fila.estadoSync)
        assertNull(fila.errorSync) // el error se limpia al corregir
    }

    @Test
    fun `eliminar - 404 del servidor borra localmente y una nunca enviada se borra sin request`() = runTest {
        solicitudes.insertar(entidad(1, 7, EstadoSyncSolicitud.SINCRONIZADO))
        solicitudes.insertar(entidad(2, null, EstadoSyncSolicitud.PENDIENTE_CREAR).copy(errorSync = "inválida"))
        coEvery { api.eliminarSolicitud(7) } returns Response.error(404, """{"mensaje":"No existe"}""".toResponseBody("application/json".toMediaType()))

        repo.eliminarSolicitud(1)
        repo.eliminarSolicitud(2)

        assertTrue(solicitudes.filas.value.isEmpty())
        coVerify(exactly = 1) { api.eliminarSolicitud(any()) }
    }

    @Test
    fun `eliminar sin conexion queda oculta como PENDIENTE_ELIMINAR`() = runTest {
        solicitudes.insertar(entidad(1, 7, EstadoSyncSolicitud.SINCRONIZADO))
        coEvery { api.eliminarSolicitud(7) } throws IOException()

        repo.eliminarSolicitud(1)

        assertEquals(EstadoSyncSolicitud.PENDIENTE_ELIMINAR, solicitudes.filas.value.getValue(1).estadoSync)
        assertTrue(repo.solicitudes.first().isEmpty())
        verify { programador.programar() }
    }

    // ---------------------------------------------------------------- favoritos y escaneos: push

    @Test
    fun `favoritos - 409 al agregar queda SINCRONIZADO y 404 al eliminar se borra`() = runTest {
        favoritos.guardar(FavoritoEntity(3, 10, EstadoSyncFavorito.PENDIENTE_AGREGAR))
        favoritos.guardar(FavoritoEntity(5, 10, EstadoSyncFavorito.PENDIENTE_ELIMINAR))
        coEvery { api.agregarFavorito(any()) } throws http(409, """{"mensaje":"duplicado"}""")
        coEvery { api.eliminarFavorito(D, 5) } returns Response.error(404, "{}".toResponseBody("application/json".toMediaType()))
        coEvery { api.favoritos(D) } returns listOf(FavoritoDto(1, D, 3, "2026-11-27T01:00:00Z"))

        assertTrue(repo.sincronizar() is Resultado.Exito)

        assertEquals(mapOf(3 to EstadoSyncFavorito.SINCRONIZADO), favoritos.filas.value.mapValues { it.value.estadoSync })
    }

    @Test
    fun `escaneo - se envia su codigoQr y el favorito creado por el servidor no se duplica`() = runTest {
        // Lo que deja el Modo Feria: escaneo pendiente + favorito local pendiente.
        escaneos.insertar(EscaneoEntity(codigoQr = "CIMUC-P-004", idProyecto = 4, fechaEscaneo = 5, estadoSync = EstadoSyncEscaneo.PENDIENTE_CREAR))
        favoritos.guardar(FavoritoEntity(4, 5, EstadoSyncFavorito.PENDIENTE_AGREGAR))
        coEvery { api.agregarFavorito(any()) } returns FavoritoDto(1, D, 4, "2026-11-27T01:00:00Z")
        coEvery { api.registrarEscaneo(match { it.codigoQr == "CIMUC-P-004" && it.dispositivoId == D }) } returns
            EscaneoDto(9, D, "CIMUC-P-004", 4, "Edificio Experimental", "2026-11-27T01:00:00Z", favoritoCreado = false)
        coEvery { api.favoritos(D) } returns listOf(FavoritoDto(1, D, 4, "2026-11-27T01:00:00Z"))
        coEvery { api.escaneos(D) } returns listOf(EscaneoDto(9, D, "CIMUC-P-004", 4, "Edificio Experimental", "2026-11-27T01:00:00Z"))

        repo.sincronizar()

        val escaneo = escaneos.filas.value.values.single()
        assertEquals(9L, escaneo.remoteId)
        assertEquals(EstadoSyncEscaneo.SINCRONIZADO, escaneo.estadoSync)
        assertEquals(listOf(4), favoritos.filas.value.keys.toList())
        assertEquals(EstadoSyncFavorito.SINCRONIZADO, favoritos.filas.value.getValue(4).estadoSync)
    }

    @Test
    fun `escaneo con QR desconocido se descarta`() = runTest {
        escaneos.insertar(EscaneoEntity(codigoQr = "CIMUC-P-999", idProyecto = 99, fechaEscaneo = 5, estadoSync = EstadoSyncEscaneo.PENDIENTE_CREAR))
        coEvery { api.registrarEscaneo(any()) } throws http(404, """{"mensaje":"El código QR no corresponde"}""")

        repo.sincronizar()

        assertTrue(escaneos.filas.value.isEmpty())
    }

    @Test
    fun `sin conexion en el push corta todo lo demas`() = runTest {
        solicitudes.insertar(entidad(1, null, EstadoSyncSolicitud.PENDIENTE_CREAR))
        favoritos.guardar(FavoritoEntity(3, 10, EstadoSyncFavorito.PENDIENTE_AGREGAR))
        coEvery { api.crearSolicitud(any()) } throws IOException()

        val r = repo.sincronizar()

        assertEquals(TipoError.SIN_CONEXION, (r as Resultado.Error).error.tipo)
        coVerify(exactly = 0) { api.agregarFavorito(any()) }
        coVerify(exactly = 0) { api.favoritos(any()) }
        assertEquals(EstadoSyncFavorito.PENDIENTE_AGREGAR, favoritos.filas.value.getValue(3).estadoSync)
    }

    // ---------------------------------------------------------------- pull y reconciliación

    @Test
    fun `reconciliacion de solicitudes - el servidor manda en lo SINCRONIZADO y no pisa lo pendiente`() = runTest {
        solicitudes.insertar(entidad(1, 7, EstadoSyncSolicitud.SINCRONIZADO))                 // cambió en el servidor
        solicitudes.insertar(entidad(2, 8, EstadoSyncSolicitud.SINCRONIZADO))                 // borrada en el servidor
        solicitudes.insertar(entidad(3, 9, EstadoSyncSolicitud.PENDIENTE_ACTUALIZAR))         // edición local sin enviar
        coEvery { api.actualizarSolicitud(9, any()) } throws http(503, "{}")                  // no se pudo empujar
        coEvery { api.solicitudes(D) } returns listOf(
            dto(7, estado = "RESPONDIDA", mensaje = "Mensaje del servidor"),
            dto(9, estado = "EN_REVISION", mensaje = "Versión vieja del servidor"),
            dto(11, estado = "EN_REVISION", mensaje = "Creada desde otro cliente")
        )

        repo.sincronizar()

        val filas = solicitudes.filas.value
        assertEquals(EstadoSolicitud.RESPONDIDA, filas.getValue(1).estado)
        assertEquals("Mensaje del servidor", filas.getValue(1).mensaje)
        assertNull("borrada en el servidor", filas[2])
        assertEquals("Mensaje local editado", filas.getValue(3).mensaje)
        assertEquals(EstadoSyncSolicitud.PENDIENTE_ACTUALIZAR, filas.getValue(3).estadoSync)
        val nueva = filas.values.single { it.remoteId == 11L }
        assertEquals(EstadoSyncSolicitud.SINCRONIZADO, nueva.estadoSync)
        assertEquals(3 + 1 - 1, filas.size)
    }

    @Test
    fun `reconciliacion de favoritos - agrega los del servidor, quita los borrados alla y conserva los pendientes`() = runTest {
        favoritos.guardar(FavoritoEntity(1, 10, EstadoSyncFavorito.SINCRONIZADO))      // eliminado con curl
        favoritos.guardar(FavoritoEntity(2, 10, EstadoSyncFavorito.SINCRONIZADO))      // sigue
        favoritos.guardar(FavoritoEntity(6, 10, EstadoSyncFavorito.PENDIENTE_AGREGAR)) // no se pudo empujar
        coEvery { api.agregarFavorito(any()) } throws http(503, "{}")
        coEvery { api.favoritos(D) } returns listOf(
            FavoritoDto(1, D, 2, "2026-11-27T01:00:00Z"),
            FavoritoDto(2, D, 8, "2026-11-27T02:00:00Z") // marcado desde otro cliente
        )

        repo.sincronizar()

        val f = favoritos.filas.value
        assertEquals(setOf(2, 6, 8), f.keys)
        assertEquals(EstadoSyncFavorito.SINCRONIZADO, f.getValue(8).estadoSync)
        assertEquals(java.time.Instant.parse("2026-11-27T02:00:00Z").toEpochMilli(), f.getValue(8).fechaCreacion)
        assertEquals(EstadoSyncFavorito.PENDIENTE_AGREGAR, f.getValue(6).estadoSync)
    }

    @Test
    fun `reconciliacion de escaneos - trae los del servidor sin duplicar los ya sincronizados`() = runTest {
        escaneos.insertar(EscaneoEntity(remoteId = 9, codigoQr = "CIMUC-P-004", idProyecto = 4, fechaEscaneo = 5, estadoSync = EstadoSyncEscaneo.SINCRONIZADO))
        coEvery { api.escaneos(D) } returns listOf(
            EscaneoDto(9, D, "CIMUC-P-004", 4, "Edificio", "2026-11-27T01:00:00Z"),
            EscaneoDto(10, D, "CIMUC-P-002", 2, "Ciclo de Vida", "2026-11-27T01:00:00Z")
        )

        repo.sincronizar()

        assertEquals(setOf(9L, 10L), escaneos.filas.value.values.mapNotNull { it.remoteId }.toSet())
    }

    @Test
    fun `sincronizarEnSegundoPlano lanza una pasada en el scope de la app`() = runTest {
        repo.sincronizarEnSegundoPlano()
        coVerify { api.solicitudes(D) }
    }

    // ---------------------------------------------------------------- ramas del motor de sync (auditoría Fase 7)

    private fun noContent(codigo: Int, cuerpo: String = "{}") =
        Response.error<Unit>(codigo, cuerpo.toResponseBody("application/json".toMediaType()))

    @Test
    fun dadaUnaEdicionDeUnaSincronizada_cuandoElPutResponde200_entoncesQuedaSincronizadaConLosDatosDelServidor() = runTest {
        solicitudes.insertar(entidad(1, 7, EstadoSyncSolicitud.SINCRONIZADO))
        val cuerpo = slot<SolicitudRequestDto>()
        coEvery { api.actualizarSolicitud(7, capture(cuerpo)) } returns dto(7, estado = "EN_REVISION", mensaje = "Nuevo mensaje")
        coEvery { api.solicitudes(D) } returns listOf(dto(7, estado = "EN_REVISION", mensaje = "Nuevo mensaje"))

        val r = repo.actualizarSolicitud(1, datos.copy(mensaje = " Nuevo mensaje "))

        assertTrue(r is ResultadoEnvio.Enviada)
        assertEquals("Nuevo mensaje", cuerpo.captured.mensaje)
        assertNull("la app nunca cambia el estado", cuerpo.captured.estado)
        val fila = solicitudes.filas.value.getValue(1)
        assertEquals(EstadoSyncSolicitud.SINCRONIZADO, fila.estadoSync)
        assertEquals(EstadoSolicitud.EN_REVISION, fila.estado)
    }

    @Test
    fun dadaUnaEdicion_cuandoElPutResponde404_entoncesSeQuitaDeLaListaYSeAvisa() = runTest {
        solicitudes.insertar(entidad(1, 7, EstadoSyncSolicitud.PENDIENTE_ACTUALIZAR))
        coEvery { api.actualizarSolicitud(7, any()) } throws http(404, """{"mensaje":"No existe la solicitud 7"}""")
        val avisos = mutableListOf<String>()
        val recolector = scope.launch { repo.avisos.collect { avisos += it } }

        assertTrue(repo.sincronizar() is Resultado.Exito)

        assertTrue(solicitudes.filas.value.isEmpty())
        assertEquals("Una solicitud ya no existe en el servidor y se quitó de la lista", avisos.single())
        recolector.cancel()
    }

    @Test
    fun dadaUnaEdicion_cuandoElPutResponde400_entoncesQuedaElErrorVisibleEnElRegistro() = runTest {
        solicitudes.insertar(entidad(1, 7, EstadoSyncSolicitud.PENDIENTE_ACTUALIZAR))
        coEvery { api.actualizarSolicitud(7, any()) } throws http(400, """{"mensaje":"Campos inválidos","campos":{"email":"no válido"}}""")

        repo.sincronizar()

        val fila = solicitudes.filas.value.getValue(1)
        assertEquals("Campos inválidos", fila.errorSync)
        assertEquals(mapOf("email" to "no válido"), fila.camposError)
        assertEquals(EstadoSyncSolicitud.PENDIENTE_ACTUALIZAR, fila.estadoSync)
    }

    @Test
    fun dadaUnaEliminacion_cuandoElServidorResponde204_entoncesSeBorraLocalmente() = runTest {
        solicitudes.insertar(entidad(1, 7, EstadoSyncSolicitud.SINCRONIZADO))
        coEvery { api.eliminarSolicitud(7) } returns Response.success(204, Unit)

        repo.eliminarSolicitud(1)

        assertTrue(solicitudes.filas.value.isEmpty())
        verify(exactly = 0) { programador.programar() }
    }

    @Test
    fun dadaUnaEliminacion_cuandoElServidorFalla500_entoncesSigueOcultaYSeReintentaDespues() = runTest {
        solicitudes.insertar(entidad(1, 7, EstadoSyncSolicitud.SINCRONIZADO))
        coEvery { api.eliminarSolicitud(7) } returns noContent(500)

        repo.eliminarSolicitud(1)

        assertEquals(EstadoSyncSolicitud.PENDIENTE_ELIMINAR, solicitudes.filas.value.getValue(1).estadoSync)
        assertEquals(TipoError.SERVIDOR, repo.estado.value.ultimoError?.tipo)
        verify { programador.programar() }
    }

    @Test
    fun dadaUnaSolicitudQueNoExiste_cuandoSeEditaOElimina_entoncesNoHaceNadaRemoto() = runTest {
        assertTrue(repo.actualizarSolicitud(99, datos) is ResultadoEnvio.Fallida)
        repo.eliminarSolicitud(99)
        coVerify(exactly = 0) { api.actualizarSolicitud(any(), any()) }
        coVerify(exactly = 0) { api.eliminarSolicitud(any()) }
    }

    @Test
    fun dadosFavoritosPendientes_cuandoElProyectoNoExisteOElBorradoFunciona_entoncesSeQuitanLocalmente() = runTest {
        favoritos.guardar(FavoritoEntity(3, 10, EstadoSyncFavorito.PENDIENTE_AGREGAR))
        favoritos.guardar(FavoritoEntity(5, 10, EstadoSyncFavorito.PENDIENTE_ELIMINAR))
        coEvery { api.agregarFavorito(any()) } throws http(404, """{"mensaje":"No existe el proyecto 3"}""")
        coEvery { api.eliminarFavorito(D, 5) } returns Response.success(204, Unit)

        assertTrue(repo.sincronizar() is Resultado.Exito)

        assertTrue(favoritos.filas.value.isEmpty())
    }

    @Test
    fun dadosFavoritoYEscaneoPendientes_cuandoElServidorFalla_entoncesQuedanPendientesYSeProgramaReintento() = runTest {
        favoritos.guardar(FavoritoEntity(5, 10, EstadoSyncFavorito.PENDIENTE_ELIMINAR))
        escaneos.insertar(EscaneoEntity(codigoQr = "CIMUC-P-001", idProyecto = 1, fechaEscaneo = 1, estadoSync = EstadoSyncEscaneo.PENDIENTE_CREAR))
        coEvery { api.eliminarFavorito(D, 5) } returns noContent(500)
        coEvery { api.registrarEscaneo(any()) } throws http(503, """{"mensaje":"Servicio de catálogo no disponible"}""")

        val r = repo.sincronizar()

        assertEquals(TipoError.SERVIDOR, (r as Resultado.Error).error.tipo)
        assertEquals(EstadoSyncFavorito.PENDIENTE_ELIMINAR, favoritos.filas.value.getValue(5).estadoSync)
        assertEquals(EstadoSyncEscaneo.PENDIENTE_CREAR, escaneos.filas.value.values.single().estadoSync)
        verify { programador.programar() }
    }

    @Test
    fun dadoQueElPullFalla_cuandoSincroniza_entoncesNoTocaRoomYDevuelveElError() = runTest {
        solicitudes.insertar(entidad(1, 7, EstadoSyncSolicitud.SINCRONIZADO))
        coEvery { api.solicitudes(D) } throws http(500)

        val r = repo.sincronizar()

        assertEquals(TipoError.SERVIDOR, (r as Resultado.Error).error.tipo)
        assertEquals("lo sincronizado no se borra si el pull falla", 1, solicitudes.filas.value.size)
        assertEquals(false, repo.estado.value.sincronizando)
    }

    @Test
    fun dadaUnaSolicitudGuardada_cuandoSeObservaPorLocalId_entoncesLlegaComoDominio() = runTest {
        solicitudes.insertar(entidad(4, 40, EstadoSyncSolicitud.PENDIENTE_ACTUALIZAR))
        val s = repo.observarSolicitud(4).first()!!
        assertEquals(40L, s.remoteId)
        assertTrue(s.pendienteSync)
        assertNull(repo.observarSolicitud(5).first())
    }

    // ---------------------------------------------------------------- idempotencia con idCliente (Fase 8)

    /** ms-vinculacion simulado con su índice único (dispositivoId, idCliente). */
    private inner class ServidorIdempotente {
        val guardadas = mutableMapOf<String, SolicitudDto>()
        val posts = mutableListOf<SolicitudRequestDto>()
        var cortarRespuestas = 0 // cuántas respuestas de POST se "pierden" (timeout) después de guardar

        fun instalar() {
            coEvery { api.crearSolicitud(any()) } answers {
                val req = firstArg<SolicitudRequestDto>()
                posts += req
                val clave = requireNotNull(req.idCliente) { "la app debe enviar siempre idCliente" }
                val dtoGuardado = guardadas.getOrPut(clave) {
                    dto(100L + guardadas.size, mensaje = req.mensaje).copy(idCliente = clave)
                }
                if (cortarRespuestas > 0) {
                    cortarRespuestas--
                    throw java.net.SocketTimeoutException("timeout")
                }
                dtoGuardado
            }
            coEvery { api.solicitudes(D) } answers { guardadas.values.toList() }
        }
    }

    @Test
    fun dadoUnTimeoutDespuesDeQueElServidorGuardo_cuandoSeReintenta_entoncesNoQuedaNingunDuplicado() = runTest {
        val servidor = ServidorIdempotente().apply { instalar(); cortarRespuestas = 1 }

        val primero = repo.crearSolicitud(datos)
        assertTrue("el timeout deja la solicitud pendiente", primero is ResultadoEnvio.Pendiente)
        assertEquals(1, servidor.guardadas.size)

        assertTrue(repo.sincronizar() is Resultado.Exito) // reintento (WorkManager o la próxima pasada)

        assertEquals(2, servidor.posts.size)
        assertEquals("los dos POST llevan la misma clave", 1, servidor.posts.map { it.idCliente }.toSet().size)
        assertEquals("el servidor tiene una sola solicitud", 1, servidor.guardadas.size)
        val fila = solicitudes.filas.value.values.single()
        assertEquals(100L, fila.remoteId)
        assertEquals(EstadoSyncSolicitud.SINCRONIZADO, fila.estadoSync)
        assertEquals(servidor.posts.first().idCliente, fila.idCliente)
        assertEquals(1, repo.solicitudes.first().size)
    }

    @Test
    fun dadaUnaSolicitudNueva_cuandoSeCrea_entoncesGuardaYEnviaUnIdClienteUuid() = runTest {
        val servidor = ServidorIdempotente().apply { instalar() }

        repo.crearSolicitud(datos)

        val clave = servidor.posts.single().idCliente!!
        java.util.UUID.fromString(clave)
        assertEquals(clave, solicitudes.filas.value.values.single().idCliente)
    }

    @Test
    fun dadaUnaFilaAnteriorALaV3SinClave_cuandoSeEnvia_entoncesSeLeAsignaUnaYSeConserva() = runTest {
        val servidor = ServidorIdempotente().apply { instalar() }
        solicitudes.insertar(entidad(1, null, EstadoSyncSolicitud.PENDIENTE_CREAR)) // idCliente = null

        repo.sincronizar()

        val enviada = servidor.posts.single().idCliente
        assertTrue(enviada != null)
        assertEquals(enviada, solicitudes.filas.value.getValue(1).idCliente)
        assertEquals(EstadoSyncSolicitud.SINCRONIZADO, solicitudes.filas.value.getValue(1).estadoSync)
    }

    @Test
    fun dadoUnReintentoQueDevuelveLaVersionViejaDelServidor_cuandoElUsuarioEditoEntremedio_entoncesSeEnviaComoPut() = runTest {
        // El POST original llegó con "Mensaje original"; el usuario editó antes de recibir respuesta.
        solicitudes.insertar(entidad(1, null, EstadoSyncSolicitud.PENDIENTE_CREAR).copy(idCliente = "c1", mensaje = "Mensaje editado"))
        coEvery { api.crearSolicitud(any()) } returns dto(55, mensaje = "Mensaje original").copy(idCliente = "c1")
        val put = slot<SolicitudRequestDto>()
        coEvery { api.actualizarSolicitud(55, capture(put)) } returns dto(55, mensaje = "Mensaje editado").copy(idCliente = "c1")
        coEvery { api.solicitudes(D) } returns listOf(dto(55, mensaje = "Mensaje editado").copy(idCliente = "c1"))

        assertTrue(repo.sincronizar() is Resultado.Exito)

        assertEquals("Mensaje editado", put.captured.mensaje)
        val fila = solicitudes.filas.value.getValue(1)
        assertEquals(55L, fila.remoteId)
        assertEquals("Mensaje editado", fila.mensaje)
        assertEquals(EstadoSyncSolicitud.SINCRONIZADO, fila.estadoSync)
        assertEquals(1, solicitudes.filas.value.size)
    }

    @Test
    fun dadaUnaCreacionPendienteQueElServidorYaTiene_cuandoLlegaElPull_entoncesNoSeInsertaUnaCopia() = runTest {
        // El POST se cortó (SIN_CONEXION de un timeout) pero otra pasada solo alcanzó a hacer el pull.
        solicitudes.insertar(entidad(1, null, EstadoSyncSolicitud.PENDIENTE_CREAR).copy(idCliente = "c9", errorSync = "x"))
        coEvery { api.solicitudes(D) } returns listOf(dto(77).copy(idCliente = "C9"))

        repo.sincronizar()

        assertEquals("sin copia duplicada", 1, solicitudes.filas.value.size)
        assertEquals(null, solicitudes.filas.value.getValue(1).remoteId)
    }
}
