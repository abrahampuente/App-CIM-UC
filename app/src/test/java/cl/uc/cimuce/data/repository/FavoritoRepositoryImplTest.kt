package cl.uc.cimuce.data.repository

import cl.uc.cimuce.data.local.dao.FavoritoDao
import cl.uc.cimuce.data.local.entity.EstadoSyncFavorito
import cl.uc.cimuce.data.local.entity.FavoritoEntity
import io.mockk.coEvery
import io.mockk.coJustRun
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FavoritoRepositoryImplTest {

    // El repositorio arma su Flow al construirse: el DAO debe tener ese stub antes.
    private val dao = mockk<FavoritoDao> { every { observarVisibles() } returns flowOf(emptyList()) }
    private val repo = FavoritoRepositoryImpl(dao, reloj = { 42L })

    @Before
    fun preparar() {
        coJustRun { dao.guardar(any()) }
        coJustRun { dao.eliminar(any()) }
        coJustRun { dao.cambiarEstado(any(), any()) }
    }

    private fun existente(estado: EstadoSyncFavorito) = FavoritoEntity(5, 10L, estado)

    @Test
    fun `favoritos expone los ids en el orden de Room`() = runTest {
        every { dao.observarVisibles() } returns flowOf(listOf(FavoritoEntity(3, 20, EstadoSyncFavorito.SINCRONIZADO), existente(EstadoSyncFavorito.PENDIENTE_AGREGAR)))
        assertEquals(listOf(3, 5), FavoritoRepositoryImpl(dao).favoritos.first())
    }

    @Test
    fun `alternar un proyecto nuevo lo agrega como PENDIENTE_AGREGAR`() = runTest {
        coEvery { dao.obtener(5) } returns null
        repo.alternar(5)
        coVerify { dao.guardar(FavoritoEntity(5, 42L, EstadoSyncFavorito.PENDIENTE_AGREGAR)) }
    }

    @Test
    fun `alternar uno que nunca se sincronizo lo borra localmente`() = runTest {
        coEvery { dao.obtener(5) } returns existente(EstadoSyncFavorito.PENDIENTE_AGREGAR)
        repo.alternar(5)
        coVerify { dao.eliminar(5) }
    }

    @Test
    fun `alternar uno sincronizado lo marca PENDIENTE_ELIMINAR y viceversa`() = runTest {
        coEvery { dao.obtener(5) } returns existente(EstadoSyncFavorito.SINCRONIZADO)
        repo.alternar(5)
        coVerify { dao.cambiarEstado(5, EstadoSyncFavorito.PENDIENTE_ELIMINAR) }

        coEvery { dao.obtener(5) } returns existente(EstadoSyncFavorito.PENDIENTE_ELIMINAR)
        repo.alternar(5)
        coVerify { dao.cambiarEstado(5, EstadoSyncFavorito.SINCRONIZADO) }
    }

    @Test
    fun `agregarSiFalta es idempotente`() = runTest {
        coEvery { dao.obtener(5) } returns null
        assertTrue(repo.agregarSiFalta(5))
        coEvery { dao.obtener(5) } returns existente(EstadoSyncFavorito.PENDIENTE_AGREGAR)
        assertFalse(repo.agregarSiFalta(5))
        coEvery { dao.obtener(5) } returns existente(EstadoSyncFavorito.PENDIENTE_ELIMINAR)
        assertTrue(repo.agregarSiFalta(5))
        coVerify(exactly = 1) { dao.guardar(any()) }
    }
}
