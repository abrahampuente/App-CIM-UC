package cl.uc.cimuce.vinculacion.dto;

import java.time.Instant;

/** Escaneo registrado; favoritoCreado indica si el escaneo agregó el proyecto a favoritos. */
public record EscaneoResponse(
        Long idEscaneo,
        String dispositivoId,
        String codigoQr,
        Long idProyecto,
        String tituloProyecto,
        Instant fechaEscaneo,
        Boolean favoritoCreado
) {
}
