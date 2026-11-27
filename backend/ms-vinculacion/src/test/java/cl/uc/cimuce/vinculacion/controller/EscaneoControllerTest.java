package cl.uc.cimuce.vinculacion.controller;

import cl.uc.cimuce.vinculacion.dto.EscaneoRequest;
import cl.uc.cimuce.vinculacion.dto.EscaneoResponse;
import cl.uc.cimuce.vinculacion.exception.CatalogoNoDisponibleException;
import cl.uc.cimuce.vinculacion.exception.RecursoNoEncontradoException;
import cl.uc.cimuce.vinculacion.service.EscaneoService;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EscaneoController.class)
class EscaneoControllerTest {

    private static final String BASE = "/api/v1/escaneos";
    private static final String D = Fixtures.DISPOSITIVO;
    private static final EscaneoResponse ESCANEO = new EscaneoResponse(4L, D, "CIMUC-P-001", 1L,
            "Sistema de Uniones Mecánicas para CLT en Zonas Sísmicas", Instant.parse("2026-11-26T15:00:00Z"), true);

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private EscaneoService service;

    private static String cuerpo(String qr) {
        return "{\"dispositivoId\":\"" + D + "\",\"codigoQr\":\"" + qr + "\"}";
    }

    @Test
    void registrarDevuelve201() throws Exception {
        when(service.registrar(any(EscaneoRequest.class))).thenReturn(ESCANEO);
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(cuerpo("cimuc-p-001")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/escaneos/4")))
                .andExpect(jsonPath("$.idProyecto").value(1))
                .andExpect(jsonPath("$.tituloProyecto").value("Sistema de Uniones Mecánicas para CLT en Zonas Sísmicas"))
                .andExpect(jsonPath("$.favoritoCreado").value(true));
    }

    @Test
    void registrarConFormatoQrInvalidoDa400() throws Exception {
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(cuerpo("https://otro.qr")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.codigoQr").value("debe tener el formato CIMUC-P-000"));
    }

    @Test
    void registrarQrDesconocidoDa404() throws Exception {
        when(service.registrar(any(EscaneoRequest.class)))
                .thenThrow(new RecursoNoEncontradoException("El código QR CIMUC-P-999 no corresponde a ningún proyecto"));
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(cuerpo("CIMUC-P-999")))
                .andExpect(status().isNotFound());
    }

    @Test
    void registrarConCatalogoCaidoDa503() throws Exception {
        when(service.registrar(any(EscaneoRequest.class))).thenThrow(new CatalogoNoDisponibleException(new RuntimeException()));
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(cuerpo("CIMUC-P-001")))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.mensaje").value("Servicio de catálogo no disponible"));
    }

    @Test
    void listarYObtener() throws Exception {
        when(service.listar(D)).thenReturn(List.of(ESCANEO));
        when(service.obtener(4L)).thenReturn(ESCANEO);
        mvc.perform(get(BASE).param("dispositivoId", D)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get(BASE + "/4")).andExpect(status().isOk()).andExpect(jsonPath("$.codigoQr").value("CIMUC-P-001"));
    }
}
