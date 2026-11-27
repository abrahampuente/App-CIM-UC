package cl.uc.cimuce.vinculacion.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import cl.uc.cimuce.vinculacion.client.CatalogoClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** B2: el error uniforme queda documentado en /v3/api-docs y referenciado desde las operaciones. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ErrorResponseOpenApiCustomizerTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private CatalogoClient catalogoClient;

    @Test
    void apiDocsIncluyeErrorResponseYLoUsaEnLasRespuestasDeError() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.schemas.ErrorResponse.properties.mensaje").exists())
                .andExpect(jsonPath("$.components.schemas.ErrorResponse.properties.campos").exists())
                .andExpect(jsonPath("$.components.schemas.ErrorResponse.properties.timestamp").exists())
                .andExpect(jsonPath("$.paths['/api/v1/solicitudes'].post.responses['503'].content['application/json'].schema['$ref']")
                        .value("#/components/schemas/ErrorResponse"))
                .andExpect(jsonPath("$.paths['/api/v1/solicitudes'].post.responses").value(org.hamcrest.Matchers.allOf(
                        org.hamcrest.Matchers.hasKey("200"), org.hamcrest.Matchers.hasKey("201"), org.hamcrest.Matchers.hasKey("409"))))
                .andExpect(jsonPath("$.components.schemas.SolicitudRequest.properties.idCliente").exists())
                .andExpect(jsonPath("$.components.schemas.SolicitudResponse.properties.idCliente").exists())
                .andExpect(jsonPath("$.paths['/api/v1/escaneos'].get.responses['500'].content['application/json'].schema['$ref']")
                        .value("#/components/schemas/ErrorResponse"));
    }
}
