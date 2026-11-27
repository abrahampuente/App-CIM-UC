package cl.uc.cimuce.catalogo.repository;

import cl.uc.cimuce.catalogo.entity.Novedad;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NovedadRepository extends JpaRepository<Novedad, Long> {

    List<Novedad> findAllByOrderByIdNovedadAsc();
}
