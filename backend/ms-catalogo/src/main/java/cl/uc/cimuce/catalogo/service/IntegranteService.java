package cl.uc.cimuce.catalogo.service;

import cl.uc.cimuce.catalogo.dto.IntegranteResponse;
import cl.uc.cimuce.catalogo.dto.ProyectoResponse;
import cl.uc.cimuce.catalogo.entity.Integrante;
import cl.uc.cimuce.catalogo.exception.RecursoNoEncontradoException;
import cl.uc.cimuce.catalogo.mapper.CatalogoMapper;
import cl.uc.cimuce.catalogo.repository.IntegranteRepository;
import cl.uc.cimuce.catalogo.repository.ProyectoIntegranteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class IntegranteService {

    private final IntegranteRepository integranteRepository;
    private final ProyectoIntegranteRepository relacionRepository;

    public IntegranteService(IntegranteRepository integranteRepository, ProyectoIntegranteRepository relacionRepository) {
        this.integranteRepository = integranteRepository;
        this.relacionRepository = relacionRepository;
    }

    public List<IntegranteResponse> listar() {
        return integranteRepository.findAllByOrderByIdIntegranteAsc().stream()
                .map(CatalogoMapper::toResponse)
                .toList();
    }

    public IntegranteResponse obtener(Long id) {
        return CatalogoMapper.toResponse(buscar(id));
    }

    public List<ProyectoResponse> proyectosDe(Long idIntegrante) {
        buscar(idIntegrante);
        return relacionRepository.findProyectosDeIntegrante(idIntegrante).stream()
                .map(CatalogoMapper::toResponse)
                .toList();
    }

    private Integrante buscar(Long id) {
        return integranteRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un integrante con id " + id));
    }
}
