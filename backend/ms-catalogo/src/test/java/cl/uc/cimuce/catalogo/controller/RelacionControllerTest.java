package cl.uc.cimuce.catalogo.controller;

import cl.uc.cimuce.catalogo.dto.RelacionResponse;
import cl.uc.cimuce.catalogo.service.RelacionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RelacionController.class)
class RelacionControllerTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private RelacionService service;

    @Test
    void listarRelaciones() throws Exception {
        when(service.listar()).thenReturn(List.of(new RelacionResponse(4L, 7L, 3)));
        mvc.perform(get("/api/v1/proyectos-integrantes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idProyecto").value(4))
                .andExpect(jsonPath("$[0].idIntegrante").value(7))
                .andExpect(jsonPath("$[0].orden").value(3));
    }

    @Test
    void soloLectura() throws Exception {
        mvc.perform(post("/api/v1/proyectos-integrantes"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
    }
}
