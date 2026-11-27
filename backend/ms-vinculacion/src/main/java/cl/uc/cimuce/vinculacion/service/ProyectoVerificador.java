package cl.uc.cimuce.vinculacion.service;

import cl.uc.cimuce.vinculacion.client.CatalogoClient;
import cl.uc.cimuce.vinculacion.client.ProyectoResumen;
import cl.uc.cimuce.vinculacion.exception.RecursoNoEncontradoException;
import org.springframework.stereotype.Component;

/** Regla común: un idProyecto recibido debe existir en ms-catalogo (404 si no; 503 si el catálogo no responde). */
@Component
public class ProyectoVerificador {

    private final CatalogoClient catalogoClient;

    public ProyectoVerificador(CatalogoClient catalogoClient) {
        this.catalogoClient = catalogoClient;
    }

    public ProyectoResumen exigirProyecto(Long idProyecto) {
        return catalogoClient.obtenerProyecto(idProyecto)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe el proyecto " + idProyecto + " en el catálogo"));
    }
}
