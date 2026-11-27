package cl.uc.cimuce.vinculacion.dto;

import java.time.OffsetDateTime;
import java.util.Map;

/** Formato uniforme de error: {timestamp, status, error, mensaje, campos}. */
public record ErrorResponse(
        OffsetDateTime timestamp,
        int status,
        String error,
        String mensaje,
        Map<String, String> campos
) {
}
