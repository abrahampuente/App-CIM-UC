package cl.uc.cimuce.catalogo.dto;

public record NovedadResponse(
        Long idNovedad,
        String titulo,
        String resumen,
        String fecha,
        String imagenKey
) {
}
