package cl.uc.cimuce.di

import cl.uc.cimuce.data.remote.externo.ClienteOpenMeteo
import cl.uc.cimuce.data.clima.CacheClimaDataStore
import cl.uc.cimuce.data.clima.ClimaRepositoryImpl
import cl.uc.cimuce.data.clima.ClimaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.CoroutineScope
import cl.uc.cimuce.data.sync.ProgramadorWorkManager
import cl.uc.cimuce.data.sync.TransaccionadorRoom
import cl.uc.cimuce.data.sync.VinculacionRepositoryImpl
import cl.uc.cimuce.data.sync.VinculacionRepository
import android.content.Context
import androidx.room.withTransaction
import cl.uc.cimuce.BuildConfig
import cl.uc.cimuce.data.local.CimuceDatabase
import cl.uc.cimuce.data.prefs.DataStorePreferencias
import cl.uc.cimuce.data.prefs.PreferenciasRepository
import cl.uc.cimuce.data.red.MonitorConexion
import cl.uc.cimuce.data.red.MonitorConexionAndroid
import cl.uc.cimuce.data.remote.CatalogoApi
import cl.uc.cimuce.data.remote.ClienteRed
import cl.uc.cimuce.data.remote.VinculacionApi
import cl.uc.cimuce.data.repository.CatalogoRepository
import cl.uc.cimuce.data.repository.CatalogoRepositoryImpl
import cl.uc.cimuce.data.repository.FavoritoRepository
import cl.uc.cimuce.data.repository.FavoritoRepositoryImpl
import cl.uc.cimuce.data.repository.FeriaRepository
import cl.uc.cimuce.data.repository.FeriaRepositoryImpl
import cl.uc.cimuce.data.seed.SeedLocal

/** Inyección de dependencias manual (sin Hilt): una sola instancia de cada pieza por proceso. */
interface AppContainer {
    val preferencias: PreferenciasRepository
    val monitorConexion: MonitorConexion
    val catalogoApi: CatalogoApi
    val vinculacionApi: VinculacionApi
    val catalogoRepository: CatalogoRepository
    val favoritoRepository: FavoritoRepository
    val feriaRepository: FeriaRepository
    val vinculacionRepository: VinculacionRepository

    /** API externa Open-Meteo: cliente y caché propios, independiente de los microservicios. */
    val climaRepository: ClimaRepository

    /** Vive mientras viva el proceso (sincronizaciones que no dependen de una pantalla). */
    val scopeApp: CoroutineScope
}

class AppContainerImpl(context: Context) : AppContainer {

    private val appContext = context.applicationContext

    override val scopeApp: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val okHttp by lazy { ClienteRed.okHttp() }

    override val catalogoApi: CatalogoApi by lazy {
        ClienteRed.retrofit(BuildConfig.CATALOGO_BASE_URL, okHttp).create(CatalogoApi::class.java)
    }

    override val vinculacionApi: VinculacionApi by lazy {
        ClienteRed.retrofit(BuildConfig.VINCULACION_BASE_URL, okHttp).create(VinculacionApi::class.java)
    }

    private val database: CimuceDatabase by lazy { CimuceDatabase.crear(appContext) }

    override val preferencias: PreferenciasRepository by lazy { DataStorePreferencias(appContext) }

    override val monitorConexion: MonitorConexion by lazy { MonitorConexionAndroid(appContext) }

    override val catalogoRepository: CatalogoRepository by lazy {
        CatalogoRepositoryImpl(
            api = catalogoApi,
            dao = database.catalogoDao(),
            preferencias = preferencias,
            seed = SeedLocal,
            json = ClienteRed.json
        )
    }

    override val favoritoRepository: FavoritoRepository by lazy { FavoritoRepositoryImpl(database.favoritoDao()) }

    override val feriaRepository: FeriaRepository by lazy {
        FeriaRepositoryImpl(
            escaneoDao = database.escaneoDao(),
            favoritos = favoritoRepository,
            enTransaccion = { bloque -> database.withTransaction { bloque() } }
        )
    }

    override val climaRepository: ClimaRepository by lazy {
        ClimaRepositoryImpl(
            api = ClienteOpenMeteo.crearApi(),
            cache = CacheClimaDataStore(appContext),
            json = ClienteOpenMeteo.json
        )
    }

    override val vinculacionRepository: VinculacionRepository by lazy {
        VinculacionRepositoryImpl(
            api = vinculacionApi,
            solicitudDao = database.solicitudDao(),
            favoritoDao = database.favoritoDao(),
            escaneoDao = database.escaneoDao(),
            preferencias = preferencias,
            transaccion = TransaccionadorRoom(database),
            programador = ProgramadorWorkManager(appContext),
            json = ClienteRed.json,
            scope = scopeApp
        )
    }
}
