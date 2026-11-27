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
 * Migraciones reales de Room (AutoMigration) sobre los esquemas exportados en app/schemas: la v2 agrega
 * solicitud.errorSync y solicitud.camposError; la v3, solicitud.idCliente. Ninguna debe perder datos.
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

    @Test
    fun dadaUnaBaseV2ConUnaSolicitudPendiente_cuandoMigraAV3_entoncesConservaElErrorYAgregaIdClienteVacio() {
        ayudante.createDatabase(NOMBRE_V2, 2).use { db ->
            db.execSQL(
                """INSERT INTO solicitud (localId, remoteId, nombre, organizacion, email, perfil, mensaje, idProyecto,
                   estado, dispositivoId, fechaCreacion, fechaActualizacion, estadoSync, errorSync, camposError)
                   VALUES (3, NULL, 'Ana Prueba', 'Org', 'ana@ejemplo.cl', 'ACADEMIA', 'Mensaje pendiente', NULL,
                   'PENDIENTE', '11111111-2222-4333-8444-555555555555', 1000, 1000, 'PENDIENTE_CREAR',
                   'Revisa el email', '{"email":"no valido"}')"""
            )
        }

        // La v3 agrega solicitud.idCliente; la app le asigna un UUID antes del primer POST de esa fila.
        ayudante.runMigrationsAndValidate(NOMBRE_V2, 3, true).use { db ->
            db.query("SELECT estadoSync, errorSync, camposError, idCliente FROM solicitud WHERE localId = 3").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("PENDIENTE_CREAR", c.getString(0))
                assertEquals("Revisa el email", c.getString(1))
                assertEquals("{\"email\":\"no valido\"}", c.getString(2))
                assertNull("idCliente nace vacío en las filas existentes", c.getString(3))
            }
        }
    }

    @Test
    fun dadaUnaBaseV1_cuandoMigraDirectoAV3_entoncesEncadenaAmbasMigraciones() {
        ayudante.createDatabase(NOMBRE_V1_V3, 1).close()
        ayudante.runMigrationsAndValidate(NOMBRE_V1_V3, 3, true).close()
    }

    private companion object {
        const val NOMBRE = "migracion-test.db"
        const val NOMBRE_V2 = "migracion-v2-test.db"
        const val NOMBRE_V1_V3 = "migracion-v1-v3-test.db"
    }
}
