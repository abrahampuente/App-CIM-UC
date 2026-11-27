package cl.uc.cimuce.catalogo.repository;

import cl.uc.cimuce.catalogo.entity.Integrante;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IntegranteRepository extends JpaRepository<Integrante, Long> {

    List<Integrante> findAllByOrderByIdIntegranteAsc();
}
