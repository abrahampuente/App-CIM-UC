package cl.uc.cimuce.catalogo.service;

import cl.uc.cimuce.catalogo.dto.NovedadResponse;
import cl.uc.cimuce.catalogo.repository.NovedadRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NovedadServiceTest {

    @Mock
    private NovedadRepository novedadRepository;
    @InjectMocks
    private NovedadService service;

    @Test
    void listarMapeaNovedades() {
        when(novedadRepository.findAllByOrderByIdNovedadAsc())
                .thenReturn(List.of(Fixtures.novedad(1, "Congreso"), Fixtures.novedad(2, "Edificio")));
        List<NovedadResponse> r = service.listar();
        assertThat(r).extracting(NovedadResponse::titulo).containsExactly("Congreso", "Edificio");
        assertThat(r.get(0).imagenKey()).isEqualTo("img_madera_4");
        assertThat(r.get(0).fecha()).isEqualTo("Junio 2026");
    }
}
