package cl.uc.cimuce.vinculacion.repository;

import cl.uc.cimuce.vinculacion.entity.Solicitud;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SolicitudRepository extends JpaRepository<Solicitud, Long> {

    List<Solicitud> findByDispositivoIdOrderByFechaCreacionDescIdSolicitudDesc(String dispositivoId);
}
