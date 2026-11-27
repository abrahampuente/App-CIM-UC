package cl.uc.cimuce.vinculacion.service;

import cl.uc.cimuce.vinculacion.dto.SolicitudRequest;
import cl.uc.cimuce.vinculacion.dto.SolicitudResponse;
import cl.uc.cimuce.vinculacion.entity.EstadoSolicitud;
import cl.uc.cimuce.vinculacion.entity.Solicitud;
import cl.uc.cimuce.vinculacion.exception.ConflictoException;
import cl.uc.cimuce.vinculacion.exception.RecursoNoEncontradoException;
import cl.uc.cimuce.vinculacion.mapper.VinculacionMapper;
import cl.uc.cimuce.vinculacion.repository.SolicitudRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class SolicitudService {

    private final SolicitudRepository repository;
    private final ProyectoVerificador verificador;

    public SolicitudService(SolicitudRepository repository, ProyectoVerificador verificador) {
        this.repository = repository;
        this.verificador = verificador;
    }

    public List<SolicitudResponse> listarPorDispositivo(String dispositivoId) {
        return repository.findByDispositivoIdOrderByFechaCreacionDescIdSolicitudDesc(Dispositivo.normalizar(dispositivoId))
                .stream().map(VinculacionMapper::toResponse).toList();
    }

    public SolicitudResponse obtener(Long id) {
        return VinculacionMapper.toResponse(buscar(id));
    }

    /** Resultado de un POST: la solicitud y si se creó ahora (201) o ya existía con el mismo idCliente (200). */
    public record Creacion(SolicitudResponse solicitud, boolean nueva) {
    }

    /**
     * POST idempotente: si el cliente envía idCliente y ya existe una solicitud con el mismo (dispositivoId, idCliente),
     * se devuelve esa sin volver a consultar el catálogo. Sin idCliente se comporta como antes.
     */
    @Transactional
    public Creacion crearIdempotente(SolicitudRequest request) {
        return buscarPorCliente(request.dispositivoId(), request.idCliente())
                .map(existente -> new Creacion(existente, false))
                .orElseGet(() -> new Creacion(crear(request), true));
    }

    /** Solicitud ya creada con esta clave de idempotencia (vacío si idCliente es null). */
    public Optional<SolicitudResponse> buscarPorCliente(String dispositivoId, String idCliente) {
        if (idCliente == null) {
            return Optional.empty();
        }
        return repository.findByDispositivoIdAndIdCliente(Dispositivo.normalizar(dispositivoId), Dispositivo.normalizar(idCliente))
                .map(VinculacionMapper::toResponse);
    }

    @Transactional
    public SolicitudResponse crear(SolicitudRequest request) {
        if (request.idProyecto() != null) {
            verificador.exigirProyecto(request.idProyecto());
        }
        Solicitud solicitud = new Solicitud();
        VinculacionMapper.copiarDatos(request, solicitud);
        solicitud.setDispositivoId(Dispositivo.normalizar(request.dispositivoId()));
        if (request.idCliente() != null) {
            solicitud.setIdCliente(Dispositivo.normalizar(request.idCliente()));
        }
        solicitud.setEstado(request.estado() == null ? EstadoSolicitud.PENDIENTE : EstadoSolicitud.valueOf(request.estado()));
        return VinculacionMapper.toResponse(repository.save(solicitud));
    }

    /** Reemplaza los datos editables. El dispositivoId de origen no cambia; el estado se conserva si se omite. */
    @Transactional
    public SolicitudResponse actualizar(Long id, SolicitudRequest request) {
        Solicitud solicitud = buscar(id);
        exigirEditable(solicitud);
        if (request.idProyecto() != null && !Objects.equals(request.idProyecto(), solicitud.getIdProyecto())) {
            verificador.exigirProyecto(request.idProyecto());
        }
        VinculacionMapper.copiarDatos(request, solicitud);
        if (request.estado() != null) {
            solicitud.setEstado(EstadoSolicitud.valueOf(request.estado()));
        }
        return VinculacionMapper.toResponse(repository.saveAndFlush(solicitud));
    }

    @Transactional
    public SolicitudResponse cambiarEstado(Long id, String estado) {
        Solicitud solicitud = buscar(id);
        EstadoSolicitud nuevo = EstadoSolicitud.valueOf(estado);
        if (solicitud.getEstado() == nuevo) {
            return VinculacionMapper.toResponse(solicitud);
        }
        exigirEditable(solicitud);
        solicitud.setEstado(nuevo);
        return VinculacionMapper.toResponse(repository.saveAndFlush(solicitud));
    }

    @Transactional
    public void eliminar(Long id) {
        repository.delete(buscar(id));
    }

    private Solicitud buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe una solicitud con id " + id));
    }

    private static void exigirEditable(Solicitud solicitud) {
        if (solicitud.getEstado() == EstadoSolicitud.RESPONDIDA) {
            throw new ConflictoException("La solicitud " + solicitud.getIdSolicitud()
                    + " ya fue RESPONDIDA y no se puede editar");
        }
    }
}
