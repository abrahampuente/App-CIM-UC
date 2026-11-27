package cl.uc.cimuce.vinculacion.service;

import cl.uc.cimuce.vinculacion.dto.FavoritoRequest;
import cl.uc.cimuce.vinculacion.dto.FavoritoResponse;
import cl.uc.cimuce.vinculacion.entity.Favorito;
import cl.uc.cimuce.vinculacion.exception.ConflictoException;
import cl.uc.cimuce.vinculacion.exception.RecursoNoEncontradoException;
import cl.uc.cimuce.vinculacion.mapper.VinculacionMapper;
import cl.uc.cimuce.vinculacion.repository.FavoritoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class FavoritoService {

    private final FavoritoRepository repository;
    private final ProyectoVerificador verificador;

    public FavoritoService(FavoritoRepository repository, ProyectoVerificador verificador) {
        this.repository = repository;
        this.verificador = verificador;
    }

    public List<FavoritoResponse> listar(String dispositivoId) {
        return repository.findByDispositivoIdOrderByFechaCreacionDescIdFavoritoDesc(Dispositivo.normalizar(dispositivoId))
                .stream().map(VinculacionMapper::toResponse).toList();
    }

    public FavoritoResponse obtener(String dispositivoId, Long idProyecto) {
        return VinculacionMapper.toResponse(buscar(Dispositivo.normalizar(dispositivoId), idProyecto));
    }

    @Transactional
    public FavoritoResponse agregar(FavoritoRequest request) {
        String dispositivo = Dispositivo.normalizar(request.dispositivoId());
        if (repository.existsByDispositivoIdAndIdProyecto(dispositivo, request.idProyecto())) {
            throw new ConflictoException("El proyecto " + request.idProyecto() + " ya está en los favoritos de este dispositivo");
        }
        verificador.exigirProyecto(request.idProyecto());
        return VinculacionMapper.toResponse(repository.save(new Favorito(dispositivo, request.idProyecto())));
    }

    @Transactional
    public void eliminar(String dispositivoId, Long idProyecto) {
        repository.delete(buscar(Dispositivo.normalizar(dispositivoId), idProyecto));
    }

    private Favorito buscar(String dispositivo, Long idProyecto) {
        return repository.findByDispositivoIdAndIdProyecto(dispositivo, idProyecto)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "El proyecto " + idProyecto + " no está en los favoritos de este dispositivo"));
    }
}
