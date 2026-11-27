package cl.uc.cimuce.vinculacion.dto;

import cl.uc.cimuce.vinculacion.entity.EstadoSolicitud;
import cl.uc.cimuce.vinculacion.validation.ValorEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/** Cuerpo de PATCH /solicitudes/{id}/estado. */
public record EstadoRequest(
        @Schema(example = "EN_REVISION", allowableValues = {"PENDIENTE", "EN_REVISION", "RESPONDIDA"})
        @NotBlank(message = "es obligatorio")
        @ValorEnum(enumClass = EstadoSolicitud.class)
        String estado
) {
}
