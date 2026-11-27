package cl.uc.cimuce.catalogo.controller;

import cl.uc.cimuce.catalogo.dto.IntegranteResponse;
import cl.uc.cimuce.catalogo.dto.ProyectoResponse;
import cl.uc.cimuce.catalogo.entity.PerfilUsuario;
import cl.uc.cimuce.catalogo.entity.TipoContenido;
import cl.uc.cimuce.catalogo.exception.RecursoNoEncontradoException;
import cl.uc.cimuce.catalogo.service.IntegranteService;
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

@WebMvcTest(IntegranteController.class)
class IntegranteControllerTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private IntegranteService service;

    private static final IntegranteResponse VALENTINA = new IntegranteResponse(1L, "Dra. Valentina Rocamora",
            "Dra. Valentina", "Investigadora Principal", "Centro UC de Innovación en Madera");

    @Test
    void listar() throws Exception {
        when(service.listar()).thenReturn(List.of(VALENTINA));
        mvc.perform(get("/api/v1/integrantes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombreCompleto").value("Dra. Valentina Rocamora"));
    }

    @Test
    void obtener() throws Exception {
        when(service.obtener(1L)).thenReturn(VALENTINA);
        mvc.perform(get("/api/v1/integrantes/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rolCargo").value("Investigadora Principal"));
    }

    @Test
    void obtenerInexistenteDa404() throws Exception {
        when(service.obtener(9L)).thenThrow(new RecursoNoEncontradoException("No existe un integrante con id 9"));
        mvc.perform(get("/api/v1/integrantes/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe un integrante con id 9"));
    }

    @Test
    void proyectosDeIntegrante() throws Exception {
        when(service.proyectosDe(1L)).thenReturn(List.of(new ProyectoResponse(1L, "Título", "Breve", "Detalle",
                TipoContenido.PROYECTO, "Ingeniería Estructural", 2024, "En curso", "img_madera_1", "CIMUC-P-001",
                List.of(PerfilUsuario.EMPRESA))));
        mvc.perform(get("/api/v1/integrantes/1/proyectos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigoQr").value("CIMUC-P-001"));
    }
}
