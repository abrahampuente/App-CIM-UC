package cl.uc.cimuce.data.local

import cl.uc.cimuce.data.local.dao.CatalogoDao
import cl.uc.cimuce.data.model.PerfilUsuario
import io.mockk.coEvery
import io.mockk.coJustRun
import io.mockk.coVerifyOrder
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ConvertersYDaoTest {

    private val c = Converters()

    @Test
    fun dadaUnaListaDePerfiles_cuandoIdaYVuelta_entoncesSeConserva() {
        val perfiles = listOf(PerfilUsuario.EMPRESA, PerfilUsuario.SECTOR_PUBLICO)
        assertEquals("EMPRESA,SECTOR_PUBLICO", c.perfilesATexto(perfiles))
        assertEquals(perfiles, c.textoAPerfiles("EMPRESA,SECTOR_PUBLICO"))
    }

    @Test
    fun dadoTextoConPerfilesDesconocidosOVacios_cuandoSeConvierte_entoncesLosOmite() {
        assertEquals(listOf(PerfilUsuario.ACADEMIA), c.textoAPerfiles("ACADEMIA,,OTRO"))
        assertEquals(emptyList<PerfilUsuario>(), c.textoAPerfiles(""))
    }

    @Test
    fun dadoUnMapaDeErroresPorCampo_cuandoIdaYVuelta_entoncesSeConservaConTildes() {
        val mapa = mapOf("email" to "debe ser un email válido", "nombre" to "es obligatorio")
        assertEquals(mapa, c.textoAMapa(c.mapaATexto(mapa)))
        assertEquals("{}", c.mapaATexto(emptyMap()))
    }

    @Test
    fun dadoUnJsonCorrupto_cuandoSeConvierteAMapa_entoncesDevuelveVacioSinFallar() {
        assertEquals(emptyMap<String, String>(), c.textoAMapa("no es json"))
    }

    @Test
    fun cuandoReemplazaElCatalogo_entoncesBorraPrimeroLasRelacionesYLuegoInserta() = runTest {
        // Orden obligatorio por las FK: proyecto_integrante → proyecto/integrante; luego se insertan los padres primero.
        val dao = mockk<CatalogoDao>()
        coEvery { dao.reemplazarCatalogo(any(), any(), any(), any()) } coAnswers { callOriginal() }
        coJustRun { dao.borrarRelaciones() }
        coJustRun { dao.borrarProyectos() }
        coJustRun { dao.borrarIntegrantes() }
        coJustRun { dao.borrarNovedades() }
        coJustRun { dao.insertarProyectos(any()) }
        coJustRun { dao.insertarIntegrantes(any()) }
        coJustRun { dao.insertarRelaciones(any()) }
        coJustRun { dao.insertarNovedades(any()) }

        dao.reemplazarCatalogo(emptyList(), emptyList(), emptyList(), emptyList())

        coVerifyOrder {
            dao.borrarRelaciones()
            dao.borrarProyectos()
            dao.borrarIntegrantes()
            dao.borrarNovedades()
            dao.insertarProyectos(any())
            dao.insertarIntegrantes(any())
            dao.insertarRelaciones(any())
            dao.insertarNovedades(any())
        }
    }
}
