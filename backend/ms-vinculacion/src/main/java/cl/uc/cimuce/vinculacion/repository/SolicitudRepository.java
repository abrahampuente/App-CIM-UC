package cl.uc.cimuce.vinculacion.repository;

import cl.uc.cimuce.vinculacion.entity.Solicitud;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SolicitudRepository extends JpaRepository<Solicitud, Long> {

    List<Solicitud> findByDispositivoIdOrderByFechaCreacionDescIdSolicitudDesc(String dispositivoId);

    Optional<Solicitud> findByDispositivoIdAndIdCliente(String dispositivoId, String idCliente);
}
