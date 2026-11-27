package cl.uc.cimuce.catalogo.controller;

import cl.uc.cimuce.catalogo.dto.IntegranteResponse;
import cl.uc.cimuce.catalogo.dto.ProyectoRequest;
import cl.uc.cimuce.catalogo.dto.ProyectoResponse;
import cl.uc.cimuce.catalogo.entity.PerfilUsuario;
import cl.uc.cimuce.catalogo.entity.TipoContenido;
import cl.uc.cimuce.catalogo.exception.ConflictoException;
import cl.uc.cimuce.catalogo.exception.ParametroInvalidoException;
import cl.uc.cimuce.catalogo.exception.RecursoNoEncontradoException;
import cl.uc.cimuce.catalogo.service.Fixtures;
import cl.uc.cimuce.catalogo.service.ProyectoService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasKey;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProyectoController.class)
class ProyectoControllerTest {

    private static final String BASE = "/api/v1/proyectos";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;
    @MockitoBean
    private ProyectoService service;

    private static ProyectoResponse respuesta(long id) {
        return new ProyectoResponse(id, "Sistema de Uniones Mecánicas para CLT en Zonas Sísmicas", "Breve", "Detalle",
                TipoContenido.PROYECTO, "Ingeniería Estructural", 2024, "En curso", "img_madera_1",
                "CIMUC-P-001", List.of(PerfilUsuario.EMPRESA, PerfilUsuario.ACADEMIA));
    }

    @Test
    void listarConFiltros() throws Exception {
        when(service.listar("PROYECTO", "Ingeniería Estructural", "clt")).thenReturn(List.of(respuesta(1)));
        mvc.perform(get(BASE).param("tipo", "PROYECTO").param("area", "Ingeniería Estructural").param("q", "clt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].idProyecto").value(1))
                .andExpect(jsonPath("$[0].imagenKey").value("img_madera_1"))
                .andExpect(jsonPath("$[0].perfilesAfines[1]").value("ACADEMIA"));
    }

    @Test
    void listarConTipoInvalidoDa400() throws Exception {
        when(service.listar(eq("X"), any(), any())).thenThrow(new ParametroInvalidoException("tipo", "tipo inválido"));
        mvc.perform(get(BASE).param("tipo", "X"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.campos.tipo").value("tipo inválido"));
    }

    @Test
    void obtenerPorId() throws Exception {
        when(service.obtener(1L)).thenReturn(respuesta(1));
        mvc.perform(get(BASE + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoQr").value("CIMUC-P-001"))
                .andExpect(jsonPath("$.tipoContenido").value("PROYECTO"));
    }

    @Test
    void obtenerInexistenteDa404ConFormatoUniforme() throws Exception {
        when(service.obtener(999L)).thenThrow(new RecursoNoEncontradoException("No existe un proyecto con id 999"));
        mvc.perform(get(BASE + "/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.mensaje").value("No existe un proyecto con id 999"))
                .andExpect(jsonPath("$.campos").isMap());
    }

    @Test
    void idNoNumericoDa400() throws Exception {
        mvc.perform(get(BASE + "/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.id").value("formato inválido"));
    }

    @Test
    void recomendados() throws Exception {
        when(service.recomendados("EMPRESA")).thenReturn(List.of(respuesta(1)));
        mvc.perform(get(BASE + "/recomendados").param("perfil", "EMPRESA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idProyecto").value(1));
    }

    @Test
    void recomendadosSinPerfilDa400() throws Exception {
        mvc.perform(get(BASE + "/recomendados"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.perfil").value("es obligatorio"));
    }

    @Test
    void resolverQr() throws Exception {
        when(service.porCodigoQr("CIMUC-P-001")).thenReturn(respuesta(1));
        mvc.perform(get(BASE + "/qr/CIMUC-P-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idProyecto").value(1));
    }

    @Test
    void resolverQrInexistenteDa404() throws Exception {
        when(service.porCodigoQr("CIMUC-P-999")).thenThrow(new RecursoNoEncontradoException("sin proyecto"));
        mvc.perform(get(BASE + "/qr/CIMUC-P-999")).andExpect(status().isNotFound());
    }

    @Test
    void integrantesDeProyecto() throws Exception {
        when(service.integrantesDe(1L)).thenReturn(List.of(new IntegranteResponse(1L, "Dra. Valentina Rocamora",
                "Dra. Valentina", "Investigadora Principal", "Centro UC de Innovación en Madera")));
        mvc.perform(get(BASE + "/1/integrantes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombreCorto").value("Dra. Valentina"));
    }

    @Test
    void crearDevuelve201ConLocation() throws Exception {
        when(service.crear(any(ProyectoRequest.class))).thenReturn(respuesta(27));
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Fixtures.request("PROYECTO", null))))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/proyectos/27")))
                .andExpect(jsonPath("$.idProyecto").value(27));
    }

    @Test
    void crearInvalidoDa400ConCampos() throws Exception {
        Map<String, Object> invalido = Map.of(
                "titulo", "",
                "tipoContenido", "NOTICIA",
                "areaTematica", "Astronomía",
                "anoEjecucion", 1800,
                "estadoProyecto", "Cancelado",
                "imagenKey", "IMG MADERA",
                "codigoQr", "QR-1",
                "perfilesAfines", List.of("ESTUDIANTE"));
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(invalido)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.mensaje").value("La solicitud tiene campos inválidos"))
                .andExpect(jsonPath("$.campos", hasKey("titulo")))
                .andExpect(jsonPath("$.campos", hasKey("descripcionBreve")))
                .andExpect(jsonPath("$.campos", hasKey("areaTematica")))
                .andExpect(jsonPath("$.campos", hasKey("estadoProyecto")))
                .andExpect(jsonPath("$.campos", hasKey("imagenKey")))
                .andExpect(jsonPath("$.campos", hasKey("codigoQr")))
                .andExpect(jsonPath("$.campos.tipoContenido").value("debe ser uno de: PROYECTO, CAPACIDAD_ID, PUBLICACION"))
                .andExpect(jsonPath("$.campos.anoEjecucion").value("debe ser igual o posterior a 2000"))
                .andExpect(jsonPath("$.campos['perfilesAfines[0]']").exists());
        verify(service, never()).crear(any());
    }

    @Test
    void crearConJsonMalFormadoDa400() throws Exception {
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{titulo:"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El cuerpo de la solicitud no es un JSON válido"));
    }

    @Test
    void crearConQrDuplicadoDa409() throws Exception {
        when(service.crear(any(ProyectoRequest.class))).thenThrow(new ConflictoException("QR duplicado"));
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Fixtures.request("PROYECTO", "CIMUC-P-001"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("QR duplicado"));
    }

    @Test
    void actualizar() throws Exception {
        when(service.actualizar(eq(1L), any(ProyectoRequest.class))).thenReturn(respuesta(1));
        mvc.perform(put(BASE + "/1").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Fixtures.request("PROYECTO", null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idProyecto").value(1));
    }

    @Test
    void actualizarInexistenteDa404() throws Exception {
        when(service.actualizar(eq(99L), any(ProyectoRequest.class)))
                .thenThrow(new RecursoNoEncontradoException("No existe un proyecto con id 99"));
        mvc.perform(put(BASE + "/99").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Fixtures.request("PROYECTO", null))))
                .andExpect(status().isNotFound());
    }

    @Test
    void eliminarDevuelve204() throws Exception {
        mvc.perform(delete(BASE + "/1")).andExpect(status().isNoContent());
        verify(service).eliminar(1L);
    }

    @Test
    void eliminarInexistenteDa404() throws Exception {
        doThrow(new RecursoNoEncontradoException("No existe un proyecto con id 99")).when(service).eliminar(99L);
        mvc.perform(delete(BASE + "/99")).andExpect(status().isNotFound());
    }

    @Test
    void errorInesperadoDa500SinStacktrace() throws Exception {
        when(service.obtener(3L)).thenThrow(new IllegalStateException("detalle interno"));
        mvc.perform(get(BASE + "/3"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.mensaje").value("Ocurrió un error interno. Intenta nuevamente más tarde."))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    void metodoNoPermitidoDa405() throws Exception {
        mvc.perform(post(BASE + "/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isMethodNotAllowed());
    }
}
