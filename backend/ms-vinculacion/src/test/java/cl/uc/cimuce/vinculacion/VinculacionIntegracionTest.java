package cl.uc.cimuce.vinculacion;

import cl.uc.cimuce.vinculacion.client.CatalogoClient;
import cl.uc.cimuce.vinculacion.client.ProyectoResumen;
import cl.uc.cimuce.vinculacion.exception.CatalogoNoDisponibleException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Contexto completo con H2 en memoria y ms-catalogo simulado: valida JPA, @PrePersist/@PreUpdate y reglas. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VinculacionIntegracionTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;
    @MockitoBean
    private CatalogoClient catalogoClient;

    private static final ProyectoResumen P1 = new ProyectoResumen(1L, "Sistema de Uniones Mecánicas", "CIMUC-P-001");

    private JsonNode leer(String contenido) throws Exception {
        return json.readTree(contenido);
    }

    @Test
    void cicloCompletoDeSolicitud() throws Exception {
        when(catalogoClient.obtenerProyecto(1L)).thenReturn(Optional.of(P1));
        String dispositivo = UUID.randomUUID().toString();
        String cuerpo = """
                {"nombre":"Camila Fuentes","organizacion":"Constructora Ñuble Sur","email":"camila@ejemplo.cl",
                 "perfil":"EMPRESA","mensaje":"Quisiera más información sobre el proyecto.","idProyecto":1,
                 "dispositivoId":"%s"}""".formatted(dispositivo);

        JsonNode creada = leer(mvc.perform(post("/api/v1/solicitudes").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.fechaCreacion").exists())
                .andReturn().getResponse().getContentAsString());
        long id = creada.get("idSolicitud").asLong();

        mvc.perform(get("/api/v1/solicitudes").param("dispositivoId", dispositivo.toUpperCase()))
                .andExpect(jsonPath("$.length()").value(1));

        JsonNode editada = leer(mvc.perform(put("/api/v1/solicitudes/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo.replace("Camila Fuentes", "Camila Fuentes Ríos")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Camila Fuentes Ríos"))
                .andReturn().getResponse().getContentAsString());
        assertThat(java.time.Instant.parse(editada.get("fechaActualizacion").asText()))
                .isAfterOrEqualTo(java.time.Instant.parse(creada.get("fechaActualizacion").asText()));
        assertThat(editada.get("fechaCreacion").asText()).isEqualTo(creada.get("fechaCreacion").asText());

        mvc.perform(patch("/api/v1/solicitudes/" + id + "/estado").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"RESPONDIDA\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("RESPONDIDA"));
        mvc.perform(put("/api/v1/solicitudes/" + id).contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isConflict());

        mvc.perform(delete("/api/v1/solicitudes/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/solicitudes/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void favoritosYEscaneos() throws Exception {
        when(catalogoClient.obtenerProyecto(1L)).thenReturn(Optional.of(P1));
        when(catalogoClient.resolverQr("CIMUC-P-001")).thenReturn(Optional.of(P1));
        when(catalogoClient.resolverQr("CIMUC-P-999")).thenReturn(Optional.empty());
        String d = UUID.randomUUID().toString();
        String fav = "{\"dispositivoId\":\"" + d + "\",\"idProyecto\":1}";

        mvc.perform(post("/api/v1/favoritos").contentType(MediaType.APPLICATION_JSON).content(fav)).andExpect(status().isCreated());
        mvc.perform(post("/api/v1/favoritos").contentType(MediaType.APPLICATION_JSON).content(fav)).andExpect(status().isConflict());
        mvc.perform(delete("/api/v1/favoritos/" + d + "/1")).andExpect(status().isNoContent());
        mvc.perform(delete("/api/v1/favoritos/" + d + "/1")).andExpect(status().isNotFound());

        String escaneo = "{\"dispositivoId\":\"" + d + "\",\"codigoQr\":\"CIMUC-P-001\"}";
        mvc.perform(post("/api/v1/escaneos").contentType(MediaType.APPLICATION_JSON).content(escaneo))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.favoritoCreado").value(true));
        mvc.perform(post("/api/v1/escaneos").contentType(MediaType.APPLICATION_JSON).content(escaneo))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.favoritoCreado").value(false));
        mvc.perform(get("/api/v1/escaneos").param("dispositivoId", d)).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/v1/favoritos").param("dispositivoId", d)).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(post("/api/v1/escaneos").contentType(MediaType.APPLICATION_JSON)
                        .content(escaneo.replace("001", "999")))
                .andExpect(status().isNotFound());
    }

    @Test
    void catalogoCaidoDa503() throws Exception {
        when(catalogoClient.resolverQr(anyString())).thenThrow(new CatalogoNoDisponibleException(new RuntimeException()));
        mvc.perform(post("/api/v1/escaneos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dispositivoId\":\"" + UUID.randomUUID() + "\",\"codigoQr\":\"CIMUC-P-002\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.mensaje").value("Servicio de catálogo no disponible"));
    }

    @Test
    void postRepetidoConElMismoIdClienteNoDuplica() throws Exception {
        String dispositivo = UUID.randomUUID().toString();
        String idCliente = UUID.randomUUID().toString();
        String cuerpo = """
                {"nombre":"Camila Fuentes","organizacion":"Constructora","email":"camila@ejemplo.cl",
                 "perfil":"EMPRESA","mensaje":"Reintento tras un timeout del cliente.",
                 "dispositivoId":"%s","idCliente":"%s"}""".formatted(dispositivo, idCliente);

        long primera = leer(mvc.perform(post("/api/v1/solicitudes").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idCliente").value(idCliente))
                .andReturn().getResponse().getContentAsString()).get("idSolicitud").asLong();

        mvc.perform(post("/api/v1/solicitudes").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idSolicitud").value(primera));

        mvc.perform(get("/api/v1/solicitudes").param("dispositivoId", dispositivo))
                .andExpect(jsonPath("$.length()").value(1));

        // Otro dispositivo puede usar el mismo idCliente sin chocar, y sin idCliente se crean dos.
        String otro = cuerpo.replace(dispositivo, UUID.randomUUID().toString());
        mvc.perform(post("/api/v1/solicitudes").contentType(MediaType.APPLICATION_JSON).content(otro))
                .andExpect(status().isCreated());
        String sinCliente = cuerpo.replace(",\"idCliente\":\"" + idCliente + "\"", "");
        mvc.perform(post("/api/v1/solicitudes").contentType(MediaType.APPLICATION_JSON).content(sinCliente))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/solicitudes").contentType(MediaType.APPLICATION_JSON).content(sinCliente))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/v1/solicitudes").param("dispositivoId", dispositivo))
                .andExpect(jsonPath("$.length()").value(3));
    }
}
