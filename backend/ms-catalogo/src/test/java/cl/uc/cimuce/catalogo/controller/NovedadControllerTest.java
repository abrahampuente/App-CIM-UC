package cl.uc.cimuce.catalogo.controller;

import cl.uc.cimuce.catalogo.dto.NovedadResponse;
import cl.uc.cimuce.catalogo.service.NovedadService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(NovedadController.class)
class NovedadControllerTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private NovedadService service;

    @Test
    void listar() throws Exception {
        when(service.listar()).thenReturn(List.of(new NovedadResponse(1L, "Congreso", "Resumen", "Septiembre 2026", "img_madera_1")));
        mvc.perform(get("/api/v1/novedades"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].fecha").value("Septiembre 2026"));
    }

    @Test
    void rutaInexistenteDa404Uniforme() throws Exception {
        mvc.perform(get("/api/v1/no-existe"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
