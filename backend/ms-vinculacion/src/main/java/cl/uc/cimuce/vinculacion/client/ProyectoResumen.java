package cl.uc.cimuce.vinculacion.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Subconjunto de ProyectoResponse de ms-catalogo que necesita este servicio. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProyectoResumen(Long idProyecto, String titulo, String codigoQr) {
}
