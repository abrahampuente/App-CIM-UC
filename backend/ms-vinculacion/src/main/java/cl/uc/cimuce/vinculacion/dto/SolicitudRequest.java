package cl.uc.cimuce.vinculacion.dto;

import cl.uc.cimuce.vinculacion.entity.EstadoSolicitud;
import cl.uc.cimuce.vinculacion.entity.Formatos;
import cl.uc.cimuce.vinculacion.entity.PerfilUsuario;
import cl.uc.cimuce.vinculacion.validation.ValorEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Cuerpo de POST y PUT /solicitudes. */
public record SolicitudRequest(

        @Schema(example = "Camila Fuentes")
        @NotBlank(message = "es obligatorio")
        @Size(min = 2, max = 80, message = "debe tener entre 2 y 80 caracteres")
        String nombre,

        @Schema(example = "Constructora Ñuble Sur")
        @NotBlank(message = "es obligatoria")
        @Size(min = 2, max = 120, message = "debe tener entre 2 y 120 caracteres")
        String organizacion,

        @Schema(example = "camila.fuentes@ejemplo.cl")
        @NotBlank(message = "es obligatorio")
        @Size(max = 120, message = "no puede superar 120 caracteres")
        @Email(regexp = Formatos.REGEX_EMAIL, message = "debe ser un email válido")
        String email,

        @Schema(example = "EMPRESA", allowableValues = {"EMPRESA", "ACADEMIA", "SECTOR_PUBLICO"})
        @NotBlank(message = "es obligatorio")
        @ValorEnum(enumClass = PerfilUsuario.class)
        String perfil,

        @Schema(example = "Nos interesa conocer los ensayos de uniones mecánicas para CLT.")
        @NotBlank(message = "es obligatorio")
        @Size(min = 10, max = 1000, message = "debe tener entre 10 y 1000 caracteres")
        String mensaje,

        @Schema(example = "1", description = "Opcional; debe existir en ms-catalogo")
        @Positive(message = "debe ser un id positivo")
        Long idProyecto,

        @Schema(example = "PENDIENTE", description = "Opcional. Al crear: PENDIENTE por defecto. En PUT: conserva el actual si se omite.",
                allowableValues = {"PENDIENTE", "EN_REVISION", "RESPONDIDA"})
        @ValorEnum(enumClass = EstadoSolicitud.class)
        String estado,

        @Schema(example = "3f2b8c1e-9a4d-4e7b-8c21-5d6f7a8b9c0d")
        @NotBlank(message = "es obligatorio")
        @Pattern(regexp = Formatos.REGEX_UUID, message = Formatos.MENSAJE_UUID)
        String dispositivoId,

        @Schema(example = "8d1f0c2a-4b7e-4f19-9a3c-2e6b5d7f8a90",
                description = "Opcional. Clave de idempotencia generada por el cliente: un POST repetido con el mismo "
                        + "(dispositivoId, idCliente) devuelve la solicitud ya creada (200) en vez de crear otra. Se ignora en PUT.")
        @Pattern(regexp = Formatos.REGEX_UUID, message = Formatos.MENSAJE_UUID)
        String idCliente
) {
}
