package cl.uc.cimuce.vinculacion.dto;

import cl.uc.cimuce.vinculacion.entity.Formatos;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

public record FavoritoRequest(
        @Schema(example = "3f2b8c1e-9a4d-4e7b-8c21-5d6f7a8b9c0d")
        @NotBlank(message = "es obligatorio")
        @Pattern(regexp = Formatos.REGEX_UUID, message = Formatos.MENSAJE_UUID)
        String dispositivoId,

        @Schema(example = "3")
        @NotNull(message = "es obligatorio")
        @Positive(message = "debe ser un id positivo")
        Long idProyecto
) {
}
