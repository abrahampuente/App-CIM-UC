package cl.uc.cimuce.data.sync

import androidx.room.withTransaction
import cl.uc.cimuce.data.local.CimuceDatabase

/** Ejecuta un bloque en una transacción de Room; en los tests se reemplaza por una ejecución directa. */
interface Transaccionador {
    suspend fun <R> ejecutar(bloque: suspend () -> R): R
}

class TransaccionadorRoom(private val database: CimuceDatabase) : Transaccionador {
    override suspend fun <R> ejecutar(bloque: suspend () -> R): R = database.withTransaction { bloque() }
}
