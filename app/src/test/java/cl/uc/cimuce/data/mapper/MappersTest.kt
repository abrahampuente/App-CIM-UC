package cl.uc.cimuce.data.mapper

import cl.uc.cimuce.R
import cl.uc.cimuce.data.local.entity.EstadoSyncSolicitud
import cl.uc.cimuce.data.local.entity.IntegranteEntity
import cl.uc.cimuce.data.local.entity.NovedadEntity
import cl.uc.cimuce.data.local.entity.SolicitudEntity
import cl.uc.cimuce.data.model.EstadoSolicitud
import cl.uc.cimuce.data.model.PerfilUsuario
import cl.uc.cimuce.data.model.ProyectoIntegrante
import cl.uc.cimuce.data.remote.dto.SolicitudDto
import cl.uc.cimuce.data.seed.SeedLocal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MappersTest {

    // ------------------------------------------------------------ catálogo

    @Test
    fun dadaUnaEntidadDeIntegrante_cuandoSeMapea_entoncesConservaTodosLosCampos() {
        val i = IntegranteEntity(4, "María José Soto", "María José", "Investigadora", "CIM UC").aDominio()
        assertEquals(4, i.idIntegrante)
        assertEquals("María José Soto", i.nombreCompleto)
        assertEquals("María José", i.nombreCorto)
        assertEquals("Investigadora", i.rolCargo)
        assertEquals("CIM UC", i.organizacionAsociada)
    }

    @Test
    fun dadaUnaNovedadConImagenKey_cuandoSeMapea_entoncesUsaElDrawableLocal() {
        val n = NovedadEntity(2, "Título", "Resumen", "Junio 2026", "img_madera_4").aDominio()
        assertEquals(2, n.idNovedad)
        assertEquals("Junio 2026", n.fecha)
        assertEquals(R.drawable.img_madera_4, n.imagen)
    }

    @Test
    fun dadaUnaImagenKeyDesconocida_cuandoSeMapea_entoncesUsaLaImagenPorDefecto() {
        assertEquals(R.drawable.img_madera_1, ImagenesLocales.drawable("img_que_no_existe"))
        assertEquals("img_madera_6", ImagenesLocales.clave(R.drawable.img_madera_6))
        assertEquals(ImagenesLocales.CLAVE_POR_DEFECTO, ImagenesLocales.clave(-1))
    }

    @Test
    fun dadoElSeed_cuandoSeConvierteAEntidadesYDeVuelta_entoncesEsIdentico() {
        SeedLocal.proyectos().forEach { p -> assertEquals(p, p.aEntity().aDominio()) }
        SeedLocal.integrantes().forEach { i -> assertEquals(i, i.aEntity().aDominio()) }
        SeedLocal.novedades().forEach { n -> assertEquals(n, n.aEntity().aDominio()) }
    }

    @Test
    fun dadasRelacionesDelSeed_cuandoSeConviertenAEntidades_entoncesNumeraElOrdenDentroDeCadaEquipo() {
        val entidades = listOf(
            ProyectoIntegrante(1, 10, 3), ProyectoIntegrante(2, 10, 1), ProyectoIntegrante(3, 11, 1)
        ).aEntities()
        assertEquals(listOf(0, 1), entidades.filter { it.idProyecto == 10 }.map { it.orden })
        assertEquals(listOf(3, 1), entidades.filter { it.idProyecto == 10 }.map { it.idIntegrante })
        assertEquals(0, entidades.single { it.idProyecto == 11 }.orden)
    }

    @Test
    fun dadosVariosCampos_cuandoSeArmaElTextoDeBusqueda_entoncesLosNormalizaSeparadosPorSaltoDeLinea() {
        assertEquals("construccion\nanalisis", textoBusqueda("Construcción", "ANÁLISIS"))
    }

    // ------------------------------------------------------------ vinculación

    private fun dto(perfil: String = "ACADEMIA", estado: String = "EN_REVISION", fecha: String = "2026-11-27T01:00:00.123Z") = SolicitudDto(
        idSolicitud = 15, nombre = "Ana", organizacion = "Org", email = "ana@ejemplo.cl", perfil = perfil,
        mensaje = "Hola", idProyecto = 4, estado = estado, dispositivoId = "d", fechaCreacion = fecha, fechaActualizacion = fecha
    )

    @Test
    fun dadaUnaFechaIso_cuandoSeConvierte_entoncesDevuelveEpochMillisOElRespaldo() {
        assertEquals(1_764_205_200_123L, instanteAMillis("2025-11-27T01:00:00.123Z", 0))
        assertEquals(42L, instanteAMillis("no es una fecha", 42))
        assertEquals(42L, instanteAMillis(null, 42))
    }

    @Test
    fun dadaUnaSolicitudDelServidor_cuandoSeConvierte_entoncesQuedaSincronizadaConSuLocalId() {
        val e = dto().aEntity(localId = 7, ahora = 1L)
        assertEquals(7L, e.localId)
        assertEquals(15L, e.remoteId)
        assertEquals(PerfilUsuario.ACADEMIA, e.perfil)
        assertEquals(EstadoSolicitud.EN_REVISION, e.estado)
        assertEquals(4, e.idProyecto)
        assertEquals(EstadoSyncSolicitud.SINCRONIZADO, e.estadoSync)
        assertEquals(instanteAMillis("2026-11-27T01:00:00.123Z", 0), e.fechaCreacion)
    }

    @Test
    fun dadosPerfilEstadoYFechaDesconocidos_cuandoSeConvierte_entoncesUsaValoresSegurosSinFallar() {
        val e = dto(perfil = "OTRO", estado = "ARCHIVADA", fecha = "???").aEntity(ahora = 99L)
        assertEquals(PerfilUsuario.EMPRESA, e.perfil)
        assertEquals(EstadoSolicitud.PENDIENTE, e.estado)
        assertEquals(99L, e.fechaCreacion)
        assertEquals(99L, e.fechaActualizacion)
    }

    private val entidad = SolicitudEntity(
        localId = 3, remoteId = null, nombre = "Ana", organizacion = "Org", email = "ana@ejemplo.cl",
        perfil = PerfilUsuario.SECTOR_PUBLICO, mensaje = "Hola", idProyecto = null, estado = EstadoSolicitud.RESPONDIDA,
        dispositivoId = "d", fechaCreacion = 5, fechaActualizacion = 6, estadoSync = EstadoSyncSolicitud.PENDIENTE_CREAR,
        errorSync = "Revisa el email", camposError = mapOf("email" to "no válido")
    )

    @Test
    fun dadaUnaFilaLocal_cuandoSeArmaElRequest_entoncesElEstadoSoloViajaSiSePide() {
        val sinEstado = entidad.aRequest(enviarEstado = false)
        assertNull(sinEstado.estado)
        assertNull(sinEstado.idProyecto)
        assertEquals("SECTOR_PUBLICO", sinEstado.perfil)
        assertEquals("RESPONDIDA", entidad.copy(idProyecto = 2).aRequest(enviarEstado = true).estado)
        assertEquals(2L, entidad.copy(idProyecto = 2).aRequest(enviarEstado = true).idProyecto)
    }

    @Test
    fun dadaUnaFilaPendiente_cuandoSeMapeaAlDominio_entoncesMarcaPendienteYNoEditableSiEstaRespondida() {
        val s = entidad.aDominio()
        assertTrue(s.pendienteSync)
        assertFalse("RESPONDIDA es final", s.editable)
        assertEquals("Revisa el email", s.errorSync)
        assertEquals(mapOf("email" to "no válido"), s.camposError)
        val sincronizada = entidad.copy(estadoSync = EstadoSyncSolicitud.SINCRONIZADO, estado = EstadoSolicitud.PENDIENTE).aDominio()
        assertFalse(sincronizada.pendienteSync)
        assertTrue(sincronizada.editable)
    }
}
