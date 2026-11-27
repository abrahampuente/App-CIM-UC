package cl.uc.cimuce.vinculacion.repository;

import cl.uc.cimuce.vinculacion.entity.Escaneo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EscaneoRepository extends JpaRepository<Escaneo, Long> {

    List<Escaneo> findByDispositivoIdOrderByFechaEscaneoDescIdEscaneoDesc(String dispositivoId);
}
