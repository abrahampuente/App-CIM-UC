package cl.uc.cimuce.vinculacion.dto;

import java.time.Instant;

public record FavoritoResponse(
        Long idFavorito,
        String dispositivoId,
        Long idProyecto,
        Instant fechaCreacion
) {
}
