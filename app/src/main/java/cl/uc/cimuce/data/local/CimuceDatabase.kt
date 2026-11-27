package cl.uc.cimuce.data.local

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import cl.uc.cimuce.data.local.dao.CatalogoDao
import cl.uc.cimuce.data.local.dao.EscaneoDao
import cl.uc.cimuce.data.local.dao.FavoritoDao
import cl.uc.cimuce.data.local.dao.SolicitudDao
import cl.uc.cimuce.data.local.entity.EscaneoEntity
import cl.uc.cimuce.data.local.entity.FavoritoEntity
import cl.uc.cimuce.data.local.entity.IntegranteEntity
import cl.uc.cimuce.data.local.entity.NovedadEntity
import cl.uc.cimuce.data.local.entity.ProyectoEntity
import cl.uc.cimuce.data.local.entity.ProyectoIntegranteEntity
import cl.uc.cimuce.data.local.entity.SolicitudEntity

/** Base local (v1 → v2 → v3): todas las tablas (catálogo + vinculación) definidas desde ya para evitar migraciones. */
@Database(
    entities = [
        ProyectoEntity::class,
        IntegranteEntity::class,
        ProyectoIntegranteEntity::class,
        NovedadEntity::class,
        FavoritoEntity::class,
        SolicitudEntity::class,
        EscaneoEntity::class
    ],
    version = 3,
    exportSchema = true,
    // v2 (Fase 4): solicitud.errorSync y solicitud.camposError. Solo agrega columnas → migración automática.
    // v3 (Fase 8): solicitud.idCliente (clave de idempotencia del POST). También solo agrega una columna.
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)]
)
@TypeConverters(Converters::class)
abstract class CimuceDatabase : RoomDatabase() {

    abstract fun catalogoDao(): CatalogoDao
    abstract fun favoritoDao(): FavoritoDao
    abstract fun solicitudDao(): SolicitudDao
    abstract fun escaneoDao(): EscaneoDao

    companion object {
        fun crear(context: Context): CimuceDatabase =
            Room.databaseBuilder(context.applicationContext, CimuceDatabase::class.java, "cimuce.db").build()
    }
}
