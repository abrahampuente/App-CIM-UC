package cl.uc.cimuce.data.repository

import cl.uc.cimuce.data.local.dao.EscaneoDao
import cl.uc.cimuce.data.local.entity.EscaneoEntity
import cl.uc.cimuce.data.local.entity.EstadoSyncEscaneo
import cl.uc.cimuce.data.seed.SeedLocal
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeriaRepositoryImplTest {

    private val escaneoDao = mockk<EscaneoDao>()
    private val favoritos = mockk<FavoritoRepository>()
    private var transacciones = 0
    private val repo = FeriaRepositoryImpl(
        escaneoDao = escaneoDao,
        favoritos = favoritos,
        enTransaccion = { bloque -> transacciones++; bloque() },
        reloj = { 99L }
    )

    @Test
    fun `registrar un escaneo lo guarda pendiente y agrega el favorito en una transaccion`() = runTest {
        val escaneo = slot<EscaneoEntity>()
        coEvery { escaneoDao.insertar(capture(escaneo)) } returns 1L
        coEvery { favoritos.agregarSiFalta(1) } returns true

        val agregado = repo.registrarEscaneo(SeedLocal.getPorId(1)!!)

        assertTrue(agregado)
        assertEquals(1, transacciones)
        assertEquals("CIMUC-P-001", escaneo.captured.codigoQr)
        assertEquals(1, escaneo.captured.idProyecto)
        assertEquals(99L, escaneo.captured.fechaEscaneo)
        assertEquals(EstadoSyncEscaneo.PENDIENTE_CREAR, escaneo.captured.estadoSync)
        coVerify { favoritos.agregarSiFalta(1) }
    }

    @Test(expected = IllegalArgumentException::class)
    fun `un item sin QR no se puede registrar`() = runTest {
        repo.registrarEscaneo(SeedLocal.getPorId(13)!!) // capacidad I+D: sin QR
    }
}
