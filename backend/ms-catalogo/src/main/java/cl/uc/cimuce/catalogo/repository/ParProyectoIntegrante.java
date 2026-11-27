package cl.uc.cimuce.catalogo.repository;

/** Proyección liviana de la tabla proyecto_integrante (solo ids, sin cargar entidades). */
public record ParProyectoIntegrante(Long idProyecto, Long idIntegrante) {
}
