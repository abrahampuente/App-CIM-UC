package cl.uc.cimuce.ui

import cl.uc.cimuce.ui.screens.escaner.EscanerQrViewModel
import cl.uc.cimuce.ui.screens.inicio.ClimaViewModel
import cl.uc.cimuce.ui.screens.solicitud.FormularioSolicitudViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.uc.cimuce.CimuceApplication
import cl.uc.cimuce.di.AppContainer
import cl.uc.cimuce.ui.screens.contacto.ContactoViewModel
import cl.uc.cimuce.ui.screens.detalle.DetalleViewModel
import cl.uc.cimuce.ui.screens.explorar.ExplorarViewModel
import cl.uc.cimuce.ui.screens.inicio.InicioViewModel
import cl.uc.cimuce.ui.screens.novedades.NovedadesViewModel

/** Fábrica única de ViewModels: toma las dependencias del AppContainer de la Application. */
object AppViewModelProvider {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val c = contenedor()
            AppViewModel(c.catalogoRepository, c.favoritoRepository, c.preferencias, c.vinculacionRepository)
        }
        initializer { InicioViewModel(contenedor().catalogoRepository) }
        initializer { ClimaViewModel(contenedor().climaRepository) }
        initializer {
            val c = contenedor()
            EscanerQrViewModel(c.catalogoRepository, c.feriaRepository, c.vinculacionRepository)
        }
        initializer { ExplorarViewModel(createSavedStateHandle(), contenedor().catalogoRepository) }
        initializer { DetalleViewModel(createSavedStateHandle(), contenedor().catalogoRepository) }
        initializer { NovedadesViewModel(contenedor().catalogoRepository) }
        initializer {
            val c = contenedor()
            ContactoViewModel(c.vinculacionRepository, c.catalogoRepository, c.scopeApp)
        }
        initializer {
            val c = contenedor()
            FormularioSolicitudViewModel(c.vinculacionRepository, c.catalogoRepository, c.preferencias)
        }
    }
}

private fun CreationExtras.contenedor(): AppContainer =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as CimuceApplication).container
