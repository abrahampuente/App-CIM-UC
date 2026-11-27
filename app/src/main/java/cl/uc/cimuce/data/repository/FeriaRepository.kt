package cl.uc.cimuce.data.repository

import cl.uc.cimuce.data.local.dao.EscaneoDao
import cl.uc.cimuce.data.local.entity.EscaneoEntity
import cl.uc.cimuce.data.local.entity.EstadoSyncEscaneo
import cl.uc.cimuce.data.model.Proyecto

/** Modo Feria: cada QR escaneado queda registrado y su proyecto pasa a "Mis guardados". */
interface FeriaRepository {
    /** Devuelve true si el escaneo agregó el proyecto a favoritos (false si ya estaba). */
    suspend fun registrarEscaneo(proyecto: Proyecto): Boolean
}

class FeriaRepositoryImpl(
    private val escaneoDao: EscaneoDao,
    private val favoritos: FavoritoRepository,
    /** Ejecuta el bloque en una transacción de Room (en tests, directamente). */
    private val enTransaccion: suspend (suspend () -> Boolean) -> Boolean,
    private val reloj: () -> Long = System::currentTimeMillis
) : FeriaRepository {

    override suspend fun registrarEscaneo(proyecto: Proyecto): Boolean {
        val codigo = requireNotNull(proyecto.codigoQr) { "El proyecto ${proyecto.idProyecto} no tiene código QR" }
        return enTransaccion {
            escaneoDao.insertar(
                EscaneoEntity(
                    codigoQr = codigo,
                    idProyecto = proyecto.idProyecto,
                    fechaEscaneo = reloj(),
                    estadoSync = EstadoSyncEscaneo.PENDIENTE_CREAR
                )
            )
            favoritos.agregarSiFalta(proyecto.idProyecto)
        }
    }
}
