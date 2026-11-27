package cl.uc.cimuce.vinculacion.repository;

import cl.uc.cimuce.vinculacion.entity.Favorito;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FavoritoRepository extends JpaRepository<Favorito, Long> {

    List<Favorito> findByDispositivoIdOrderByFechaCreacionDescIdFavoritoDesc(String dispositivoId);

    Optional<Favorito> findByDispositivoIdAndIdProyecto(String dispositivoId, Long idProyecto);

    boolean existsByDispositivoIdAndIdProyecto(String dispositivoId, Long idProyecto);
}
