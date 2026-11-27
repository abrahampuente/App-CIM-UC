package cl.uc.cimuce.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Migración real de Room v1 → v2 (AutoMigration) sobre los esquemas exportados en app/schemas:
 * la v2 solo agrega solicitud.errorSync y solicitud.camposError, y no debe perder datos.
 */
@RunWith(AndroidJUnit4::class)
class MigracionCimuceDatabaseTest {

    @get:Rule
    val ayudante = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        CimuceDatabase::class.java
    )

    @Test
    fun dadaUnaBaseV1ConDatos_cuandoMigraAV2_entoncesConservaTodoYAgregaLasColumnasNuevas() {
        ayudante.createDatabase(NOMBRE, 1).use { db ->
            db.execSQL(
                """INSERT INTO solicitud (localId, remoteId, nombre, organizacion, email, perfil, mensaje, idProyecto,
                   estado, dispositivoId, fechaCreacion, fechaActualizacion, estadoSync)
                   VALUES (7, 42, 'Ana Prueba', 'Org Sintetica', 'ana@ejemplo.cl', 'EMPRESA', 'Hola', 3,
                   'PENDIENTE', '11111111-2222-4333-8444-555555555555', 1000, 2000, 'SINCRONIZADO')"""
            )
            db.execSQL("INSERT INTO favorito (idProyecto, fechaCreacion, estadoSync) VALUES (3, 1500, 'PENDIENTE_AGREGAR')")
        }

        // validateDroppedTables = true: además compara el esquema resultante con 2.json.
        ayudante.runMigrationsAndValidate(NOMBRE, 2, true).use { db ->
            db.query("SELECT nombre, email, remoteId, estadoSync, errorSync, camposError FROM solicitud WHERE localId = 7").use { c ->
                assertTrue("la solicitud debe sobrevivir a la migración", c.moveToFirst())
                assertEquals("Ana Prueba", c.getString(0))
                assertEquals("ana@ejemplo.cl", c.getString(1))
                assertEquals(42L, c.getLong(2))
                assertEquals("SINCRONIZADO", c.getString(3))
                assertNull("errorSync nace vacío", c.getString(4))
                assertEquals("camposError toma el valor por defecto", "{}", c.getString(5))
            }
            db.query("SELECT estadoSync FROM favorito WHERE idProyecto = 3").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("PENDIENTE_AGREGAR", c.getString(0))
            }
        }
    }

    private companion object {
        const val NOMBRE = "migracion-test.db"
    }
}
