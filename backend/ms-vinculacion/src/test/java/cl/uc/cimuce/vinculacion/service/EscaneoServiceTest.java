package cl.uc.cimuce.vinculacion.service;

import cl.uc.cimuce.vinculacion.client.CatalogoClient;
import cl.uc.cimuce.vinculacion.dto.EscaneoRequest;
import cl.uc.cimuce.vinculacion.dto.EscaneoResponse;
import cl.uc.cimuce.vinculacion.entity.Escaneo;
import cl.uc.cimuce.vinculacion.entity.Favorito;
import cl.uc.cimuce.vinculacion.exception.CatalogoNoDisponibleException;
import cl.uc.cimuce.vinculacion.exception.RecursoNoEncontradoException;
import cl.uc.cimuce.vinculacion.repository.EscaneoRepository;
import cl.uc.cimuce.vinculacion.repository.FavoritoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EscaneoServiceTest {

    private static final String D = Fixtures.DISPOSITIVO;

    @Mock
    private EscaneoRepository escaneoRepository;
    @Mock
    private FavoritoRepository favoritoRepository;
    @Mock
    private CatalogoClient catalogoClient;
    @InjectMocks
    private EscaneoService service;

    private void guardarEscaneoConId() {
        when(escaneoRepository.save(any(Escaneo.class))).thenAnswer(inv -> {
            Escaneo e = inv.getArgument(0);
            e.setIdEscaneo(4L);
            return e;
        });
    }

    @Test
    void registrarResuelveQrYCreaFavorito() {
        when(catalogoClient.resolverQr("CIMUC-P-001")).thenReturn(Optional.of(Fixtures.PROYECTO_1));
        guardarEscaneoConId();
        when(favoritoRepository.existsByDispositivoIdAndIdProyecto(D, 1L)).thenReturn(false);

        EscaneoResponse r = service.registrar(new EscaneoRequest(Fixtures.DISPOSITIVO_MAYUS, " cimuc-p-001 "));

        assertThat(r.idEscaneo()).isEqualTo(4L);
        assertThat(r.codigoQr()).isEqualTo("CIMUC-P-001");
        assertThat(r.idProyecto()).isEqualTo(1L);
        assertThat(r.tituloProyecto()).isEqualTo("Sistema de Uniones Mecánicas para CLT en Zonas Sísmicas");
        assertThat(r.favoritoCreado()).isTrue();
        ArgumentCaptor<Favorito> captor = ArgumentCaptor.forClass(Favorito.class);
        verify(favoritoRepository).save(captor.capture());
        assertThat(captor.getValue().getDispositivoId()).isEqualTo(D);
        assertThat(captor.getValue().getIdProyecto()).isEqualTo(1L);
    }

    @Test
    void registrarEsIdempotenteConElFavorito() {
        when(catalogoClient.resolverQr("CIMUC-P-001")).thenReturn(Optional.of(Fixtures.PROYECTO_1));
        guardarEscaneoConId();
        when(favoritoRepository.existsByDispositivoIdAndIdProyecto(D, 1L)).thenReturn(true);
        assertThat(service.registrar(new EscaneoRequest(D, "CIMUC-P-001")).favoritoCreado()).isFalse();
        verify(favoritoRepository, never()).save(any());
    }

    @Test
    void registrarQrDesconocidoDa404() {
        when(catalogoClient.resolverQr("CIMUC-P-999")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.registrar(new EscaneoRequest(D, "CIMUC-P-999")))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("El código QR CIMUC-P-999 no corresponde a ningún proyecto");
        verify(escaneoRepository, never()).save(any());
    }

    @Test
    void registrarConCatalogoCaidoDa503() {
        when(catalogoClient.resolverQr("CIMUC-P-001")).thenThrow(new CatalogoNoDisponibleException(new RuntimeException()));
        assertThatThrownBy(() -> service.registrar(new EscaneoRequest(D, "CIMUC-P-001")))
                .isInstanceOf(CatalogoNoDisponibleException.class);
        verify(escaneoRepository, never()).save(any());
    }

    @Test
    void listarYObtener() {
        Escaneo e = new Escaneo();
        e.setIdEscaneo(4L);
        e.setDispositivoId(D);
        e.setCodigoQr("CIMUC-P-001");
        e.setIdProyecto(1L);
        e.setTituloProyecto("Título");
        when(escaneoRepository.findByDispositivoIdOrderByFechaEscaneoDescIdEscaneoDesc(D)).thenReturn(List.of(e));
        when(escaneoRepository.findById(4L)).thenReturn(Optional.of(e));
        when(escaneoRepository.findById(5L)).thenReturn(Optional.empty());

        assertThat(service.listar(Fixtures.DISPOSITIVO_MAYUS)).extracting(EscaneoResponse::codigoQr).containsExactly("CIMUC-P-001");
        assertThat(service.obtener(4L).favoritoCreado()).isNull();
        assertThatThrownBy(() -> service.obtener(5L))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe un escaneo con id 5");
    }
}
