package cl.uc.cimuce.catalogo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Contexto completo con H2 en memoria: valida seed, consultas JPQL y el ciclo crear/eliminar. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CatalogoIntegracionTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;

    @Test
    void seedCargaLosDatosDeLaApp() throws Exception {
        mvc.perform(get("/api/v1/proyectos")).andExpect(jsonPath("$.length()").value(26));
        mvc.perform(get("/api/v1/proyectos").param("tipo", "PROYECTO")).andExpect(jsonPath("$.length()").value(12));
        mvc.perform(get("/api/v1/proyectos").param("tipo", "CAPACIDAD_ID")).andExpect(jsonPath("$.length()").value(8));
        mvc.perform(get("/api/v1/proyectos").param("tipo", "PUBLICACION")).andExpect(jsonPath("$.length()").value(6));
        mvc.perform(get("/api/v1/integrantes")).andExpect(jsonPath("$.length()").value(8));
        mvc.perform(get("/api/v1/novedades")).andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[3].imagenKey").value("img_madera_4"));
        mvc.perform(get("/api/v1/proyectos/26"))
                .andExpect(jsonPath("$.titulo").value("Diseño Sísmico de Muros de Corte en Madera"))
                .andExpect(jsonPath("$.imagenKey").value("img_madera_2"))
                .andExpect(jsonPath("$.codigoQr").doesNotExist());
    }

    @Test
    void relacionesYQr() throws Exception {
        mvc.perform(get("/api/v1/proyectos/qr/CIMUC-P-012"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idProyecto").value(12));
        mvc.perform(get("/api/v1/proyectos/4/integrantes"))
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].nombreCompleto").value("Dra. Valentina Rocamora"))
                .andExpect(jsonPath("$[3].nombreCorto").value("Ing. Matías"));
        mvc.perform(get("/api/v1/integrantes/8/proyectos"))
                .andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$[0].idProyecto").value(7));
        mvc.perform(get("/api/v1/proyectos/recomendados").param("perfil", "SECTOR_PUBLICO"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/proyectos").param("q", "sismicas"))
                .andExpect(jsonPath("$[0].idProyecto").value(1));
    }

    @Test
    void relacionesCompletasConOrden() throws Exception {
        // 66 relaciones del seed; el equipo del proyecto 4 es 1, 2, 4, 7 (mismo orden que /proyectos/4/integrantes).
        mvc.perform(get("/api/v1/proyectos-integrantes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(66))
                .andExpect(jsonPath("$[0].idProyecto").value(1))
                .andExpect(jsonPath("$[0].orden").value(0))
                .andExpect(jsonPath("$[?(@.idProyecto == 4)].idIntegrante",
                        org.hamcrest.Matchers.contains(1, 2, 4, 7)))
                .andExpect(jsonPath("$[?(@.idProyecto == 4)].orden",
                        org.hamcrest.Matchers.contains(0, 1, 2, 3)));
    }

    @Test
    void crearYEliminar() throws Exception {
        String cuerpo = """
                {"titulo":"Proyecto Integración","descripcionBreve":"Breve","descripcionDetallada":"Detalle",
                 "tipoContenido":"PROYECTO","areaTematica":"Normalización","anoEjecucion":2026,
                 "estadoProyecto":"En curso","imagenKey":"img_madera_3","perfilesAfines":["ACADEMIA"]}
                """;
        String respuesta = mvc.perform(post("/api/v1/proyectos").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode creado = json.readTree(respuesta);
        long id = creado.get("idProyecto").asLong();
        assertThat(creado.get("codigoQr").asText()).isEqualTo(String.format("CIMUC-P-%03d", id));

        mvc.perform(delete("/api/v1/proyectos/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/proyectos/" + id)).andExpect(status().isNotFound());
    }
}
