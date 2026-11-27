package cl.uc.cimuce.catalogo.repository;

import cl.uc.cimuce.catalogo.entity.Proyecto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProyectoRepository extends JpaRepository<Proyecto, Long> {

    List<Proyecto> findAllByOrderByIdProyectoAsc();

    Optional<Proyecto> findByCodigoQrIgnoreCase(String codigoQr);
}
