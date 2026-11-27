package cl.uc.cimuce.catalogo.service;

import cl.uc.cimuce.catalogo.dto.IntegranteResponse;
import cl.uc.cimuce.catalogo.dto.ProyectoResponse;
import cl.uc.cimuce.catalogo.exception.RecursoNoEncontradoException;
import cl.uc.cimuce.catalogo.repository.IntegranteRepository;
import cl.uc.cimuce.catalogo.repository.ProyectoIntegranteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IntegranteServiceTest {

    @Mock
    private IntegranteRepository integranteRepository;
    @Mock
    private ProyectoIntegranteRepository relacionRepository;
    @InjectMocks
    private IntegranteService service;

    @Test
    void listarMapeaTodos() {
        when(integranteRepository.findAllByOrderByIdIntegranteAsc()).thenReturn(List.of(
                Fixtures.integrante(1, "Dra. Valentina Rocamora", "Dra. Valentina"),
                Fixtures.integrante(8, "Mg. Sofía Maturana", "Mg. Sofía")));
        assertThat(service.listar()).extracting(IntegranteResponse::idIntegrante).containsExactly(1L, 8L);
    }

    @Test
    void obtenerExistente() {
        when(integranteRepository.findById(1L))
                .thenReturn(Optional.of(Fixtures.integrante(1, "Dra. Valentina Rocamora", "Dra. Valentina")));
        IntegranteResponse r = service.obtener(1L);
        assertThat(r.nombreCompleto()).isEqualTo("Dra. Valentina Rocamora");
        assertThat(r.organizacionAsociada()).isEqualTo("Centro UC de Innovación en Madera");
    }

    @Test
    void obtenerInexistente() {
        when(integranteRepository.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.obtener(9L))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe un integrante con id 9");
    }

    @Test
    void proyectosDeIntegrante() {
        when(integranteRepository.findById(1L))
                .thenReturn(Optional.of(Fixtures.integrante(1, "Dra. Valentina Rocamora", "Dra. Valentina")));
        when(relacionRepository.findProyectosDeIntegrante(1L)).thenReturn(Fixtures.catalogo().subList(0, 2));
        assertThat(service.proyectosDe(1L)).extracting(ProyectoResponse::idProyecto).containsExactly(1L, 2L);
    }

    @Test
    void proyectosDeIntegranteInexistente() {
        when(integranteRepository.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.proyectosDe(9L)).isInstanceOf(RecursoNoEncontradoException.class);
    }
}
