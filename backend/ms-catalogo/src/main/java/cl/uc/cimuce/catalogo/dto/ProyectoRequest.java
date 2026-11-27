package cl.uc.cimuce.catalogo.dto;

import cl.uc.cimuce.catalogo.entity.Catalogos;
import cl.uc.cimuce.catalogo.entity.PerfilUsuario;
import cl.uc.cimuce.catalogo.entity.TipoContenido;
import cl.uc.cimuce.catalogo.validation.ValorEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Datos de entrada para crear o reemplazar un ítem del catálogo. */
public record ProyectoRequest(

        @Schema(example = "Sistema de Uniones Mecánicas para CLT en Zonas Sísmicas")
        @NotBlank(message = "es obligatorio")
        @Size(min = 5, max = 150, message = "debe tener entre 5 y 150 caracteres")
        String titulo,

        @NotBlank(message = "es obligatoria")
        @Size(max = 300, message = "no puede superar 300 caracteres")
        String descripcionBreve,

        @NotBlank(message = "es obligatoria")
        @Size(max = 2000, message = "no puede superar 2000 caracteres")
        String descripcionDetallada,

        @Schema(example = "PROYECTO", allowableValues = {"PROYECTO", "CAPACIDAD_ID", "PUBLICACION"})
        @NotBlank(message = "es obligatorio")
        @ValorEnum(enumClass = TipoContenido.class)
        String tipoContenido,

        @Schema(example = "Ingeniería Estructural")
        @NotBlank(message = "es obligatoria")
        @Pattern(regexp = Catalogos.REGEX_AREA,
                message = "debe ser Ingeniería Estructural, Construcción Industrializada, Sustentabilidad o Normalización")
        String areaTematica,

        @Schema(example = "2025")
        @NotNull(message = "es obligatorio")
        @Min(value = 2000, message = "debe ser igual o posterior a 2000")
        @Max(value = 2100, message = "debe ser igual o anterior a 2100")
        Integer anoEjecucion,

        @Schema(example = "En curso")
        @NotBlank(message = "es obligatorio")
        @Pattern(regexp = Catalogos.REGEX_ESTADO, message = "debe ser En curso, Finalizado o Publicado")
        String estadoProyecto,

        @Schema(example = "img_madera_1")
        @NotBlank(message = "es obligatoria")
        @Pattern(regexp = Catalogos.REGEX_IMAGEN_KEY, message = "solo admite minúsculas, dígitos y guion bajo")
        String imagenKey,

        @Schema(example = "CIMUC-P-027", description = "Opcional. Si se omite en un PROYECTO se genera automáticamente.")
        @Pattern(regexp = Catalogos.REGEX_CODIGO_QR, message = "debe tener el formato CIMUC-P-000")
        String codigoQr,

        @Schema(example = "[\"EMPRESA\", \"ACADEMIA\"]")
        @NotEmpty(message = "debe incluir al menos un perfil")
        @Size(max = 3, message = "admite como máximo 3 perfiles")
        List<@NotBlank(message = "no puede estar vacío") @ValorEnum(enumClass = PerfilUsuario.class) String> perfilesAfines
) {
}
