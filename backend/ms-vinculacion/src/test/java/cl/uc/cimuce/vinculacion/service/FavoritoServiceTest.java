package cl.uc.cimuce.vinculacion.service;

import cl.uc.cimuce.vinculacion.client.CatalogoClient;
import cl.uc.cimuce.vinculacion.dto.FavoritoRequest;
import cl.uc.cimuce.vinculacion.dto.FavoritoResponse;
import cl.uc.cimuce.vinculacion.entity.Favorito;
import cl.uc.cimuce.vinculacion.exception.CatalogoNoDisponibleException;
import cl.uc.cimuce.vinculacion.exception.ConflictoException;
import cl.uc.cimuce.vinculacion.exception.RecursoNoEncontradoException;
import cl.uc.cimuce.vinculacion.repository.FavoritoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FavoritoServiceTest {

    private static final String D = Fixtures.DISPOSITIVO;

    @Mock
    private FavoritoRepository repository;
    @Mock
    private CatalogoClient catalogoClient;

    private FavoritoService service;

    @BeforeEach
    void crearServicio() {
        service = new FavoritoService(repository, new ProyectoVerificador(catalogoClient));
    }

    private static Favorito favorito(long id, long idProyecto) {
        Favorito f = new Favorito(D, idProyecto);
        f.setIdFavorito(id);
        return f;
    }

    @Test
    void listar() {
        when(repository.findByDispositivoIdOrderByFechaCreacionDescIdFavoritoDesc(D))
                .thenReturn(List.of(favorito(2, 5), favorito(1, 1)));
        assertThat(service.listar(Fixtures.DISPOSITIVO_MAYUS)).extracting(FavoritoResponse::idProyecto).containsExactly(5L, 1L);
    }

    @Test
    void obtener() {
        when(repository.findByDispositivoIdAndIdProyecto(D, 1L)).thenReturn(Optional.of(favorito(1, 1)));
        when(repository.findByDispositivoIdAndIdProyecto(D, 2L)).thenReturn(Optional.empty());
        assertThat(service.obtener(D, 1L).idFavorito()).isEqualTo(1L);
        assertThatThrownBy(() -> service.obtener(D, 2L)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void agregarVerificaProyectoYGuarda() {
        when(repository.existsByDispositivoIdAndIdProyecto(D, 1L)).thenReturn(false);
        when(catalogoClient.obtenerProyecto(1L)).thenReturn(Optional.of(Fixtures.PROYECTO_1));
        when(repository.save(any(Favorito.class))).thenAnswer(inv -> {
            Favorito f = inv.getArgument(0);
            f.setIdFavorito(7L);
            return f;
        });
        FavoritoResponse r = service.agregar(new FavoritoRequest(Fixtures.DISPOSITIVO_MAYUS, 1L));
        assertThat(r.idFavorito()).isEqualTo(7L);
        assertThat(r.dispositivoId()).isEqualTo(D);
    }

    @Test
    void agregarDuplicadoDa409SinConsultarCatalogo() {
        when(repository.existsByDispositivoIdAndIdProyecto(D, 1L)).thenReturn(true);
        assertThatThrownBy(() -> service.agregar(new FavoritoRequest(D, 1L)))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("El proyecto 1 ya está en los favoritos de este dispositivo");
        verify(catalogoClient, never()).obtenerProyecto(anyLong());
    }

    @Test
    void agregarProyectoInexistenteDa404() {
        when(repository.existsByDispositivoIdAndIdProyecto(D, 99L)).thenReturn(false);
        when(catalogoClient.obtenerProyecto(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.agregar(new FavoritoRequest(D, 99L)))
                .isInstanceOf(RecursoNoEncontradoException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void agregarConCatalogoCaidoDa503() {
        when(repository.existsByDispositivoIdAndIdProyecto(D, 1L)).thenReturn(false);
        when(catalogoClient.obtenerProyecto(1L)).thenThrow(new CatalogoNoDisponibleException(new RuntimeException()));
        assertThatThrownBy(() -> service.agregar(new FavoritoRequest(D, 1L)))
                .isInstanceOf(CatalogoNoDisponibleException.class);
    }

    @Test
    void eliminar() {
        Favorito f = favorito(1, 1);
        when(repository.findByDispositivoIdAndIdProyecto(D, 1L)).thenReturn(Optional.of(f));
        service.eliminar(Fixtures.DISPOSITIVO_MAYUS, 1L);
        verify(repository).delete(f);
    }

    @Test
    void eliminarInexistenteDa404() {
        when(repository.findByDispositivoIdAndIdProyecto(D, 3L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.eliminar(D, 3L))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("El proyecto 3 no está en los favoritos de este dispositivo");
        verify(repository, never()).delete(any());
    }
}
