package cl.uc.cimuce.vinculacion.controller;

import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import cl.uc.cimuce.vinculacion.dto.SolicitudRequest;
import cl.uc.cimuce.vinculacion.dto.SolicitudResponse;
import cl.uc.cimuce.vinculacion.entity.EstadoSolicitud;
import cl.uc.cimuce.vinculacion.entity.PerfilUsuario;
import cl.uc.cimuce.vinculacion.exception.CatalogoNoDisponibleException;
import cl.uc.cimuce.vinculacion.exception.ConflictoException;
import cl.uc.cimuce.vinculacion.exception.RecursoNoEncontradoException;
import cl.uc.cimuce.vinculacion.service.Fixtures;
import cl.uc.cimuce.vinculacion.service.SolicitudService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SolicitudController.class)
class SolicitudControllerTest {

    private static final String BASE = "/api/v1/solicitudes";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;
    @MockitoBean
    private SolicitudService service;

    private static SolicitudResponse respuesta(long id, EstadoSolicitud estado) {
        Instant t = Instant.parse("2026-11-26T15:00:00Z");
        return new SolicitudResponse(id, "Camila Fuentes", "Constructora Ñuble Sur", "camila.fuentes@ejemplo.cl",
                PerfilUsuario.EMPRESA, "Nos interesa conocer los ensayos.", 1L, estado, Fixtures.DISPOSITIVO, t, t, null);
    }

    private String cuerpoValido() throws Exception {
        return json.writeValueAsString(Fixtures.request(1L, null));
    }

    @Test
    void crearDevuelve201ConLocation() throws Exception {
        when(service.crearIdempotente(any(SolicitudRequest.class)))
                .thenReturn(new SolicitudService.Creacion(respuesta(10, EstadoSolicitud.PENDIENTE), true));
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(cuerpoValido()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/solicitudes/10")))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.organizacion").value("Constructora Ñuble Sur"))
                .andExpect(jsonPath("$.fechaCreacion").value("2026-11-26T15:00:00Z"));
    }

    @Test
    void crearInvalidoDa400ConCadaCampo() throws Exception {
        Map<String, Object> invalido = Map.of(
                "nombre", "A",
                "organizacion", "",
                "email", "correo-invalido",
                "perfil", "ESTUDIANTE",
                "mensaje", "corto",
                "idProyecto", -1,
                "estado", "CERRADA",
                "dispositivoId", "no-es-uuid");
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(invalido)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La solicitud tiene campos inválidos"))
                .andExpect(jsonPath("$.campos.nombre").value("debe tener entre 2 y 80 caracteres"))
                .andExpect(jsonPath("$.campos", hasKey("organizacion")))
                .andExpect(jsonPath("$.campos.email").value("debe ser un email válido"))
                .andExpect(jsonPath("$.campos.perfil").value("debe ser uno de: EMPRESA, ACADEMIA, SECTOR_PUBLICO"))
                .andExpect(jsonPath("$.campos.mensaje").value("debe tener entre 10 y 1000 caracteres"))
                .andExpect(jsonPath("$.campos.idProyecto").value("debe ser un id positivo"))
                .andExpect(jsonPath("$.campos.estado").value("debe ser uno de: PENDIENTE, EN_REVISION, RESPONDIDA"))
                .andExpect(jsonPath("$.campos.dispositivoId").exists());
        verify(service, never()).crearIdempotente(any());
    }

    @Test
    void crearConProyectoInexistenteDa404() throws Exception {
        when(service.crearIdempotente(any(SolicitudRequest.class)))
                .thenThrow(new RecursoNoEncontradoException("No existe el proyecto 1 en el catálogo"));
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(cuerpoValido()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe el proyecto 1 en el catálogo"));
    }

    @Test
    void crearConCatalogoCaidoDa503SinStacktrace() throws Exception {
        when(service.crearIdempotente(any(SolicitudRequest.class)))
                .thenThrow(new CatalogoNoDisponibleException(new RuntimeException("Connection refused")));
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(cuerpoValido()))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.error").value("Service Unavailable"))
                .andExpect(jsonPath("$.mensaje").value("Servicio de catálogo no disponible"))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    void listarPorDispositivo() throws Exception {
        when(service.listarPorDispositivo(Fixtures.DISPOSITIVO)).thenReturn(List.of(respuesta(1, EstadoSolicitud.PENDIENTE)));
        mvc.perform(get(BASE).param("dispositivoId", Fixtures.DISPOSITIVO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idSolicitud").value(1));
    }

    @Test
    void listarSinDispositivoOConFormatoInvalidoDa400() throws Exception {
        mvc.perform(get(BASE))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.dispositivoId").value("es obligatorio"));
        mvc.perform(get(BASE).param("dispositivoId", "123"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La solicitud tiene parámetros inválidos"))
                .andExpect(jsonPath("$.campos.dispositivoId").exists());
    }

    @Test
    void obtenerYNoEncontrado() throws Exception {
        when(service.obtener(1L)).thenReturn(respuesta(1, EstadoSolicitud.PENDIENTE));
        when(service.obtener(2L)).thenThrow(new RecursoNoEncontradoException("No existe una solicitud con id 2"));
        mvc.perform(get(BASE + "/1")).andExpect(status().isOk()).andExpect(jsonPath("$.nombre").value("Camila Fuentes"));
        mvc.perform(get(BASE + "/2")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe una solicitud con id 2"));
    }

    @Test
    void actualizarYConflicto() throws Exception {
        when(service.actualizar(eq(1L), any(SolicitudRequest.class))).thenReturn(respuesta(1, EstadoSolicitud.EN_REVISION));
        when(service.actualizar(eq(2L), any(SolicitudRequest.class)))
                .thenThrow(new ConflictoException("La solicitud 2 ya fue RESPONDIDA y no se puede editar"));
        mvc.perform(put(BASE + "/1").contentType(MediaType.APPLICATION_JSON).content(cuerpoValido()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("EN_REVISION"));
        mvc.perform(put(BASE + "/2").contentType(MediaType.APPLICATION_JSON).content(cuerpoValido()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("La solicitud 2 ya fue RESPONDIDA y no se puede editar"));
    }

    @Test
    void cambiarEstado() throws Exception {
        when(service.cambiarEstado(1L, "RESPONDIDA")).thenReturn(respuesta(1, EstadoSolicitud.RESPONDIDA));
        mvc.perform(patch(BASE + "/1/estado").contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"RESPONDIDA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RESPONDIDA"));
    }

    @Test
    void cambiarEstadoInvalidoDa400() throws Exception {
        mvc.perform(patch(BASE + "/1/estado").contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"CERRADA\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.estado").value("debe ser uno de: PENDIENTE, EN_REVISION, RESPONDIDA"));
        mvc.perform(patch(BASE + "/1/estado").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.estado").value("es obligatorio"));
    }

    @Test
    void eliminar() throws Exception {
        doThrow(new RecursoNoEncontradoException("No existe una solicitud con id 9")).when(service).eliminar(9L);
        mvc.perform(delete(BASE + "/1")).andExpect(status().isNoContent());
        mvc.perform(delete(BASE + "/9")).andExpect(status().isNotFound());
        verify(service).eliminar(1L);
    }

    @Test
    void jsonMalFormadoYErrorGenerico() throws Exception {
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{nombre:"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El cuerpo de la solicitud no es un JSON válido"));
        when(service.obtener(3L)).thenThrow(new IllegalStateException("interno"));
        mvc.perform(get(BASE + "/3"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.mensaje").value("Ocurrió un error interno. Intenta nuevamente más tarde."));
        mvc.perform(get(BASE + "/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.id").value("formato inválido"));
    }

    // ------------------------------------------------------------ idempotencia con idCliente (Fase 8)

    private static final String ID_CLIENTE = "8d1f0c2a-4b7e-4f19-9a3c-2e6b5d7f8a90";

    private String cuerpoConCliente() throws Exception {
        SolicitudRequest r = Fixtures.request(1L, null);
        return json.writeValueAsString(new SolicitudRequest(r.nombre(), r.organizacion(), r.email(), r.perfil(),
                r.mensaje(), r.idProyecto(), r.estado(), r.dispositivoId(), ID_CLIENTE));
    }

    @Test
    void crearRepetidoConMismoIdClienteDevuelve200ConLaExistenteSinLocation() throws Exception {
        when(service.crearIdempotente(any(SolicitudRequest.class)))
                .thenReturn(new SolicitudService.Creacion(respuesta(10, EstadoSolicitud.PENDIENTE), false));
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(cuerpoConCliente()))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist("Location"))
                .andExpect(jsonPath("$.idSolicitud").value(10));
    }

    @Test
    void carreraDeDosPostConElMismoIdClienteDevuelve200ConLaGanadora() throws Exception {
        when(service.crearIdempotente(any(SolicitudRequest.class)))
                .thenThrow(new DataIntegrityViolationException("uk_solicitud_dispositivo_cliente"));
        when(service.buscarPorCliente(Fixtures.DISPOSITIVO_MAYUS, ID_CLIENTE))
                .thenReturn(Optional.of(respuesta(11, EstadoSolicitud.PENDIENTE)));
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(cuerpoConCliente()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idSolicitud").value(11));
    }

    @Test
    void violacionDeIntegridadSinIdClienteSigueSiendoConflicto() throws Exception {
        when(service.crearIdempotente(any(SolicitudRequest.class)))
                .thenThrow(new DataIntegrityViolationException("otra restriccion"));
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(cuerpoValido()))
                .andExpect(status().isConflict());
    }

    @Test
    void idClienteConFormatoInvalidoDa400() throws Exception {
        String cuerpo = cuerpoConCliente().replace(ID_CLIENTE, "no-es-uuid");
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.idCliente").exists());
    }
}
