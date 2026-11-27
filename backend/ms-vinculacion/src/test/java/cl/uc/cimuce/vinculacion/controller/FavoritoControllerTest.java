package cl.uc.cimuce.vinculacion.controller;

import cl.uc.cimuce.vinculacion.dto.FavoritoRequest;
import cl.uc.cimuce.vinculacion.dto.FavoritoResponse;
import cl.uc.cimuce.vinculacion.exception.ConflictoException;
import cl.uc.cimuce.vinculacion.exception.RecursoNoEncontradoException;
import cl.uc.cimuce.vinculacion.service.FavoritoService;
import cl.uc.cimuce.vinculacion.service.Fixtures;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FavoritoController.class)
class FavoritoControllerTest {

    private static final String BASE = "/api/v1/favoritos";
    private static final String D = Fixtures.DISPOSITIVO;
    private static final FavoritoResponse FAV = new FavoritoResponse(7L, D, 1L, Instant.parse("2026-11-26T15:00:00Z"));

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private FavoritoService service;

    private static String cuerpo(long idProyecto) {
        return "{\"dispositivoId\":\"" + D + "\",\"idProyecto\":" + idProyecto + "}";
    }

    @Test
    void listar() throws Exception {
        when(service.listar(D)).thenReturn(List.of(FAV));
        mvc.perform(get(BASE).param("dispositivoId", D))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idProyecto").value(1));
    }

    @Test
    void agregarDevuelve201ConLocation() throws Exception {
        when(service.agregar(any(FavoritoRequest.class))).thenReturn(FAV);
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(cuerpo(1)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/favoritos/" + D + "/1")))
                .andExpect(jsonPath("$.idFavorito").value(7));
    }

    @Test
    void agregarDuplicadoDa409() throws Exception {
        when(service.agregar(any(FavoritoRequest.class)))
                .thenThrow(new ConflictoException("El proyecto 1 ya está en los favoritos de este dispositivo"));
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(cuerpo(1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void agregarInvalidoDa400() throws Exception {
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{\"dispositivoId\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.idProyecto").value("es obligatorio"))
                .andExpect(jsonPath("$.campos.dispositivoId").exists());
    }

    @Test
    void obtenerYEliminar() throws Exception {
        when(service.obtener(D, 1L)).thenReturn(FAV);
        mvc.perform(get(BASE + "/" + D + "/1")).andExpect(status().isOk());
        mvc.perform(delete(BASE + "/" + D + "/1")).andExpect(status().isNoContent());
    }

    @Test
    void eliminarInexistenteDa404() throws Exception {
        doThrow(new RecursoNoEncontradoException("El proyecto 3 no está en los favoritos de este dispositivo"))
                .when(service).eliminar(D, 3L);
        mvc.perform(delete(BASE + "/" + D + "/3"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("El proyecto 3 no está en los favoritos de este dispositivo"));
    }

    @Test
    void eliminarConDispositivoInvalidoDa400() throws Exception {
        mvc.perform(delete(BASE + "/no-uuid/3"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.dispositivoId").exists());
    }
}
