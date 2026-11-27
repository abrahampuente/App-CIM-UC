package cl.uc.cimuce.catalogo.dto;

public record IntegranteResponse(
        Long idIntegrante,
        String nombreCompleto,
        String nombreCorto,
        String rolCargo,
        String organizacionAsociada
) {
}
