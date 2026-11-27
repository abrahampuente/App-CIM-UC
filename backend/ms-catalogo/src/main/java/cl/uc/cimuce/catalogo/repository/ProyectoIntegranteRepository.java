package cl.uc.cimuce.catalogo.repository;

import cl.uc.cimuce.catalogo.entity.Integrante;
import cl.uc.cimuce.catalogo.entity.Proyecto;
import cl.uc.cimuce.catalogo.entity.ProyectoIntegrante;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProyectoIntegranteRepository extends JpaRepository<ProyectoIntegrante, Long> {

    /** Integrantes de un ítem, en el orden en que se registró la relación. */
    @Query("select pi.integrante from ProyectoIntegrante pi "
            + "where pi.proyecto.idProyecto = :idProyecto order by pi.idRelacion")
    List<Integrante> findIntegrantesDeProyecto(@Param("idProyecto") Long idProyecto);

    /** Ítems en los que participa un integrante, ordenados por id. */
    @Query("select pi.proyecto from ProyectoIntegrante pi "
            + "where pi.integrante.idIntegrante = :idIntegrante order by pi.proyecto.idProyecto")
    List<Proyecto> findProyectosDeIntegrante(@Param("idIntegrante") Long idIntegrante);

    /** Pares (proyecto, integrante) ordenados por proyecto y por id de relación (= orden del equipo). */
    @Query("select new cl.uc.cimuce.catalogo.repository.ParProyectoIntegrante(pi.proyecto.idProyecto, pi.integrante.idIntegrante) "
            + "from ProyectoIntegrante pi order by pi.proyecto.idProyecto, pi.idRelacion")
    List<ParProyectoIntegrante> findParesOrdenados();

    @Modifying
    @Query("delete from ProyectoIntegrante pi where pi.proyecto.idProyecto = :idProyecto")
    void deleteByProyectoId(@Param("idProyecto") Long idProyecto);
}
