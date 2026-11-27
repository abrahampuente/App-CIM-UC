package cl.uc.cimuce.vinculacion.dto;

import cl.uc.cimuce.vinculacion.entity.EstadoSolicitud;
import cl.uc.cimuce.vinculacion.entity.PerfilUsuario;

import java.time.Instant;

public record SolicitudResponse(
        Long idSolicitud,
        String nombre,
        String organizacion,
        String email,
        PerfilUsuario perfil,
        String mensaje,
        Long idProyecto,
        EstadoSolicitud estado,
        String dispositivoId,
        Instant fechaCreacion,
        Instant fechaActualizacion,
        /** Clave de idempotencia con que se creó (null si el cliente no la envió). */
        String idCliente
) {
}
