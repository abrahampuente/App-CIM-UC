package cl.uc.cimuce.vinculacion.dto;

import cl.uc.cimuce.vinculacion.entity.Formatos;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record EscaneoRequest(
        @Schema(example = "3f2b8c1e-9a4d-4e7b-8c21-5d6f7a8b9c0d")
        @NotBlank(message = "es obligatorio")
        @Pattern(regexp = Formatos.REGEX_UUID, message = Formatos.MENSAJE_UUID)
        String dispositivoId,

        @Schema(example = "CIMUC-P-001")
        @NotBlank(message = "es obligatorio")
        @Pattern(regexp = Formatos.REGEX_CODIGO_QR, message = Formatos.MENSAJE_CODIGO_QR)
        String codigoQr
) {
}
