package cl.uc.cimuce.data.seed

import cl.uc.cimuce.data.model.AreaTematica
import cl.uc.cimuce.data.model.PerfilUsuario
import cl.uc.cimuce.data.model.TipoContenido
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * El seed local es el respaldo cuando no hay backend (la app nunca queda vacía) y debe ser el mismo que
 * carga ms-catalogo: 26 ítems, 8 integrantes, 4 novedades y QR solo en los 12 proyectos.
 */
class SeedLocalTest {

    @Test
    fun dadoElSeed_entoncesTieneLosMismosTotalesQueElBackend() {
        assertEquals(26, SeedLocal.proyectos().size)
        assertEquals(8, SeedLocal.integrantes().size)
        assertEquals(4, SeedLocal.novedades().size)
        assertEquals((1..26).toList(), SeedLocal.proyectos().map { it.idProyecto })
        assertEquals(12, SeedLocal.contarPorTipo(TipoContenido.PROYECTO))
    }

    @Test
    fun dadoElSeed_entoncesSoloLosProyectosTienenQrConFormatoCimuc() {
        SeedLocal.proyectos().forEach { p ->
            if (p.tipoContenido == TipoContenido.PROYECTO) assertEquals("CIMUC-P-%03d".format(p.idProyecto), p.codigoQr)
            else assertNull(p.codigoQr)
        }
    }

    @Test
    fun dadoElSeed_entoncesTodasLasRelacionesApuntanAProyectosEIntegrantesExistentes() {
        val ids = SeedLocal.proyectos().map { it.idProyecto }.toSet()
        val personas = SeedLocal.integrantes().map { it.idIntegrante }.toSet()
        assertTrue(SeedLocal.relaciones().isNotEmpty())
        SeedLocal.relaciones().forEach { assertTrue(it.idProyecto in ids && it.idIntegrante in personas) }
        assertTrue(SeedLocal.proyectos().all { it.areaTematica in AreaTematica.todas })
    }

    @Test
    fun dadoUnTextoConTildesYMayusculas_cuandoFiltra_entoncesIgnoraAmbos() {
        val conTilde = SeedLocal.filtrar(null, null, "CONSTRUCCIÓN")
        val sinTilde = SeedLocal.filtrar(null, null, "construccion")
        assertTrue(conTilde.isNotEmpty())
        assertEquals(conTilde, sinTilde)
        assertEquals(SeedLocal.getTodos(), SeedLocal.filtrar(null, null, "  "))
    }

    @Test
    fun dadosTipoYArea_cuandoFiltra_entoncesCombinaAmbos() {
        val r = SeedLocal.filtrar(TipoContenido.PROYECTO, AreaTematica.SUSTENTABILIDAD, "")
        assertTrue(r.all { it.tipoContenido == TipoContenido.PROYECTO && it.areaTematica == AreaTematica.SUSTENTABILIDAD })
        assertEquals(SeedLocal.getPorTipo(TipoContenido.PROYECTO).count { it.areaTematica == AreaTematica.SUSTENTABILIDAD }, r.size)
    }

    @Test
    fun dadoElSeed_cuandoPideRecientesRecomendadosYRelaciones_entoncesSonCoherentes() {
        val recientes = SeedLocal.getRecientes(3)
        assertEquals(3, recientes.size)
        assertEquals(recientes.sortedByDescending { it.anoEjecucion }, recientes)
        assertTrue(SeedLocal.getRecomendados(PerfilUsuario.EMPRESA).all { PerfilUsuario.EMPRESA in it.perfilesAfines })

        val equipo = SeedLocal.getIntegrantesDe(1)
        assertTrue(equipo.isNotEmpty())
        val primero = equipo.first()
        assertEquals(primero, SeedLocal.getIntegrante(primero.idIntegrante))
        assertTrue(SeedLocal.getProyectosDeIntegrante(primero.idIntegrante).any { it.idProyecto == 1 })
        assertEquals(SeedLocal.novedades(), SeedLocal.getNovedades())
        assertEquals(1, SeedLocal.getPorId(1)?.idProyecto)
        assertNull(SeedLocal.getPorId(999))
    }
}
