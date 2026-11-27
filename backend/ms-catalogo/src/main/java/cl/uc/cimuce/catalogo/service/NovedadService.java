package cl.uc.cimuce.catalogo.service;

import cl.uc.cimuce.catalogo.dto.NovedadResponse;
import cl.uc.cimuce.catalogo.mapper.CatalogoMapper;
import cl.uc.cimuce.catalogo.repository.NovedadRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class NovedadService {

    private final NovedadRepository novedadRepository;

    public NovedadService(NovedadRepository novedadRepository) {
        this.novedadRepository = novedadRepository;
    }

    public List<NovedadResponse> listar() {
        return novedadRepository.findAllByOrderByIdNovedadAsc().stream()
                .map(CatalogoMapper::toResponse)
                .toList();
    }
}
