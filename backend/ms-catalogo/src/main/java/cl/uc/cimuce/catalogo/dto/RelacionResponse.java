package cl.uc.cimuce.catalogo.dto;

/**
 * Integrante de un ítem del catálogo. orden (0, 1, 2…) es la posición dentro del equipo de ese ítem,
 * en el mismo orden que GET /proyectos/{id}/integrantes.
 */
public record RelacionResponse(Long idProyecto, Long idIntegrante, int orden) {
}
