package cl.uc.cimuce.catalogo.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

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

    @Test
    void apiDocsIncluyeErrorResponseYLoUsaEnLasRespuestasDeError() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.schemas.ErrorResponse.properties.mensaje").exists())
                .andExpect(jsonPath("$.components.schemas.ErrorResponse.properties.campos").exists())
                .andExpect(jsonPath("$.components.schemas.ErrorResponse.properties.timestamp").exists())
                .andExpect(jsonPath("$.paths['/api/v1/proyectos/{id}'].get.responses['404'].content['application/json'].schema['$ref']")
                        .value("#/components/schemas/ErrorResponse"))
                .andExpect(jsonPath("$.paths['/api/v1/proyectos'].post.responses['409']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/proyectos'].get.responses['400']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/novedades'].get.responses['500'].content['application/json'].schema['$ref']")
                        .value("#/components/schemas/ErrorResponse"));
    }
}
