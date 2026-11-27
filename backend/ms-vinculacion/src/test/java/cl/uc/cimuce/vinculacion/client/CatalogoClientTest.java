package cl.uc.cimuce.vinculacion.client;

import cl.uc.cimuce.vinculacion.exception.CatalogoNoDisponibleException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@RestClientTest(value = CatalogoClient.class, properties = "catalogo.url=http://catalogo.test")
class CatalogoClientTest {

    @Autowired
    private CatalogoClient client;
    @Autowired
    private MockRestServiceServer server;

    @Test
    void obtenerProyectoExistenteIgnoraCamposExtra() {
        server.expect(requestTo("http://catalogo.test/api/v1/proyectos/1"))
                .andRespond(withSuccess("{\"idProyecto\":1,\"titulo\":\"Sistema de Uniones\",\"codigoQr\":\"CIMUC-P-001\","
                        + "\"tipoContenido\":\"PROYECTO\",\"perfilesAfines\":[\"EMPRESA\"]}", MediaType.APPLICATION_JSON));
        assertThat(client.obtenerProyecto(1L)).contains(new ProyectoResumen(1L, "Sistema de Uniones", "CIMUC-P-001"));
    }

    @Test
    void proyectoInexistenteDevuelveVacio() {
        server.expect(requestTo("http://catalogo.test/api/v1/proyectos/99")).andRespond(withStatus(HttpStatus.NOT_FOUND));
        assertThat(client.obtenerProyecto(99L)).isEmpty();
    }

    @Test
    void resolverQr() {
        server.expect(requestTo("http://catalogo.test/api/v1/proyectos/qr/CIMUC-P-002"))
                .andRespond(withSuccess("{\"idProyecto\":2,\"titulo\":\"Ciclo de Vida\",\"codigoQr\":\"CIMUC-P-002\"}",
                        MediaType.APPLICATION_JSON));
        assertThat(client.resolverQr("CIMUC-P-002")).map(ProyectoResumen::idProyecto).contains(2L);
    }

    @Test
    void errorDelCatalogoSeTraduceANoDisponible() {
        server.expect(requestTo("http://catalogo.test/api/v1/proyectos/qr/CIMUC-P-003"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));
        assertThatThrownBy(() -> client.resolverQr("CIMUC-P-003"))
                .isInstanceOf(CatalogoNoDisponibleException.class)
                .hasMessage("Servicio de catálogo no disponible");
    }
}
