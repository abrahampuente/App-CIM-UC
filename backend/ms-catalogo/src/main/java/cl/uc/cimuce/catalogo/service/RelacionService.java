package cl.uc.cimuce.catalogo.service;

import cl.uc.cimuce.catalogo.dto.RelacionResponse;
import cl.uc.cimuce.catalogo.repository.ParProyectoIntegrante;
import cl.uc.cimuce.catalogo.repository.ProyectoIntegranteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Todas las relaciones Proyecto - Integrante en una sola respuesta (evita N+1 en la app). */
@Service
@Transactional(readOnly = true)
public class RelacionService {

    private final ProyectoIntegranteRepository relacionRepository;

    public RelacionService(ProyectoIntegranteRepository relacionRepository) {
        this.relacionRepository = relacionRepository;
    }

    /** Las filas llegan ordenadas por proyecto y por id de relación; orden se numera dentro de cada proyecto. */
    public List<RelacionResponse> listar() {
        List<ParProyectoIntegrante> pares = relacionRepository.findParesOrdenados();
        Map<Long, Integer> siguiente = new HashMap<>();
        List<RelacionResponse> relaciones = new ArrayList<>(pares.size());
        for (ParProyectoIntegrante par : pares) {
            int orden = siguiente.merge(par.idProyecto(), 1, Integer::sum) - 1;
            relaciones.add(new RelacionResponse(par.idProyecto(), par.idIntegrante(), orden));
        }
        return relaciones;
    }
}
