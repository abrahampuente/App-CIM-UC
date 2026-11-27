package cl.uc.cimuce.vinculacion.client;

import cl.uc.cimuce.vinculacion.exception.CatalogoNoDisponibleException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Optional;

/**
 * Cliente HTTP hacia ms-catalogo. Los timeouts (3 s) se configuran con spring.http.client.* en application.yml,
 * que Spring Boot aplica al RestClient.Builder autoconfigurado.
 * 404 del catálogo = el recurso no existe (Optional vacío); cualquier otra falla = catálogo no disponible (503).
 */
@Component
public class CatalogoClient {

    private static final Logger log = LoggerFactory.getLogger(CatalogoClient.class);

    private final RestClient restClient;

    public CatalogoClient(RestClient.Builder builder, @Value("${catalogo.url}") String catalogoUrl) {
        this.restClient = builder.baseUrl(catalogoUrl).build();
        log.info("CatalogoClient apuntando a {}", catalogoUrl);
    }

    public Optional<ProyectoResumen> obtenerProyecto(Long idProyecto) {
        return consultar("/api/v1/proyectos/{id}", idProyecto);
    }

    public Optional<ProyectoResumen> resolverQr(String codigoQr) {
        return consultar("/api/v1/proyectos/qr/{codigo}", codigoQr);
    }

    private Optional<ProyectoResumen> consultar(String ruta, Object variable) {
        try {
            return Optional.ofNullable(restClient.get().uri(ruta, variable).retrieve().body(ProyectoResumen.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            log.warn("ms-catalogo no respondió correctamente ({}): {}", ruta, e.getMessage());
            throw new CatalogoNoDisponibleException(e);
        }
    }
}
