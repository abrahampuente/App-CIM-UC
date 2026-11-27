package cl.uc.cimuce.catalogo.service;

import cl.uc.cimuce.catalogo.dto.RelacionResponse;
import cl.uc.cimuce.catalogo.repository.ParProyectoIntegrante;
import cl.uc.cimuce.catalogo.repository.ProyectoIntegranteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RelacionServiceTest {

    @Mock
    private ProyectoIntegranteRepository relacionRepository;
    @InjectMocks
    private RelacionService service;

    @Test
    void numeraElOrdenDentroDeCadaProyecto() {
        when(relacionRepository.findParesOrdenados()).thenReturn(List.of(
                new ParProyectoIntegrante(1L, 1L),
                new ParProyectoIntegrante(1L, 2L),
                new ParProyectoIntegrante(1L, 3L),
                new ParProyectoIntegrante(2L, 6L),
                new ParProyectoIntegrante(2L, 1L)));

        assertThat(service.listar()).containsExactly(
                new RelacionResponse(1L, 1L, 0),
                new RelacionResponse(1L, 2L, 1),
                new RelacionResponse(1L, 3L, 2),
                new RelacionResponse(2L, 6L, 0),
                new RelacionResponse(2L, 1L, 1));
    }

    @Test
    void sinRelacionesDevuelveListaVacia() {
        when(relacionRepository.findParesOrdenados()).thenReturn(List.of());
        assertThat(service.listar()).isEmpty();
    }
}
