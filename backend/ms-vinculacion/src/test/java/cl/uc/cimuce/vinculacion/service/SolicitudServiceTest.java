package cl.uc.cimuce.vinculacion.service;

import cl.uc.cimuce.vinculacion.dto.SolicitudRequest;
import cl.uc.cimuce.vinculacion.client.CatalogoClient;
import cl.uc.cimuce.vinculacion.dto.SolicitudResponse;
import cl.uc.cimuce.vinculacion.entity.EstadoSolicitud;
import cl.uc.cimuce.vinculacion.entity.PerfilUsuario;
import cl.uc.cimuce.vinculacion.entity.Solicitud;
import cl.uc.cimuce.vinculacion.exception.CatalogoNoDisponibleException;
import cl.uc.cimuce.vinculacion.exception.ConflictoException;
import cl.uc.cimuce.vinculacion.exception.RecursoNoEncontradoException;
import cl.uc.cimuce.vinculacion.repository.SolicitudRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
class SolicitudServiceTest {

    @Mock
    private SolicitudRepository repository;
    @Mock
    private CatalogoClient catalogoClient;

    private SolicitudService service;

    @BeforeEach
    void crearServicio() {
        service = new SolicitudService(repository, new ProyectoVerificador(catalogoClient));
    }

    private void guardarDevuelveConId() {
        when(repository.save(any(Solicitud.class))).thenAnswer(inv -> {
            Solicitud s = inv.getArgument(0);
            s.setIdSolicitud(10L);
            return s;
        });
    }

    @Test
    void crearSinProyectoNoConsultaElCatalogo() {
        guardarDevuelveConId();
        SolicitudResponse r = service.crear(Fixtures.request(null, null));
        assertThat(r.idSolicitud()).isEqualTo(10L);
        assertThat(r.estado()).isEqualTo(EstadoSolicitud.PENDIENTE);
        assertThat(r.dispositivoId()).isEqualTo(Fixtures.DISPOSITIVO);
        assertThat(r.email()).isEqualTo("camila.fuentes@ejemplo.cl");
        assertThat(r.organizacion()).isEqualTo("Constructora Ñuble Sur");
        assertThat(r.perfil()).isEqualTo(PerfilUsuario.EMPRESA);
        verify(catalogoClient, never()).obtenerProyecto(anyLong());
    }

    @Test
    void crearConProyectoExistenteYEstadoExplicito() {
        when(catalogoClient.obtenerProyecto(1L)).thenReturn(Optional.of(Fixtures.PROYECTO_1));
        guardarDevuelveConId();
        SolicitudResponse r = service.crear(Fixtures.request(1L, "EN_REVISION"));
        assertThat(r.idProyecto()).isEqualTo(1L);
        assertThat(r.estado()).isEqualTo(EstadoSolicitud.EN_REVISION);
    }

    @Test
    void crearConProyectoInexistenteDa404() {
        when(catalogoClient.obtenerProyecto(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.crear(Fixtures.request(99L, null)))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe el proyecto 99 en el catálogo");
        verify(repository, never()).save(any());
    }

    @Test
    void crearConCatalogoCaidoPropaga503() {
        when(catalogoClient.obtenerProyecto(1L)).thenThrow(new CatalogoNoDisponibleException(new RuntimeException("x")));
        assertThatThrownBy(() -> service.crear(Fixtures.request(1L, null)))
                .isInstanceOf(CatalogoNoDisponibleException.class)
                .hasMessage("Servicio de catálogo no disponible");
        verify(repository, never()).save(any());
    }

    @Test
    void listarNormalizaElDispositivo() {
        when(repository.findByDispositivoIdOrderByFechaCreacionDescIdSolicitudDesc(Fixtures.DISPOSITIVO))
                .thenReturn(List.of(Fixtures.solicitud(2, EstadoSolicitud.PENDIENTE, null),
                        Fixtures.solicitud(1, EstadoSolicitud.RESPONDIDA, 3L)));
        assertThat(service.listarPorDispositivo(" " + Fixtures.DISPOSITIVO_MAYUS))
                .extracting(SolicitudResponse::idSolicitud).containsExactly(2L, 1L);
    }

    @Test
    void obtenerExistenteEInexistente() {
        when(repository.findById(1L)).thenReturn(Optional.of(Fixtures.solicitud(1, EstadoSolicitud.PENDIENTE, null)));
        when(repository.findById(2L)).thenReturn(Optional.empty());
        assertThat(service.obtener(1L).nombre()).isEqualTo("José Pérez");
        assertThatThrownBy(() -> service.obtener(2L))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe una solicitud con id 2");
    }

    @Test
    void actualizarConservaDispositivoYEstadoSiSeOmite() {
        Solicitud existente = Fixtures.solicitud(1, EstadoSolicitud.EN_REVISION, null);
        existente.setDispositivoId("00000000-0000-0000-0000-000000000001");
        when(repository.findById(1L)).thenReturn(Optional.of(existente));
        when(repository.saveAndFlush(existente)).thenReturn(existente);
        SolicitudResponse r = service.actualizar(1L, Fixtures.request(null, null));
        assertThat(r.nombre()).isEqualTo("Camila Fuentes");
        assertThat(r.estado()).isEqualTo(EstadoSolicitud.EN_REVISION);
        assertThat(r.dispositivoId()).isEqualTo("00000000-0000-0000-0000-000000000001");
        verify(catalogoClient, never()).obtenerProyecto(anyLong());
    }

    @Test
    void actualizarConProyectoNuevoLoVerificaYAplicaEstado() {
        Solicitud existente = Fixtures.solicitud(1, EstadoSolicitud.PENDIENTE, 3L);
        when(repository.findById(1L)).thenReturn(Optional.of(existente));
        when(catalogoClient.obtenerProyecto(1L)).thenReturn(Optional.of(Fixtures.PROYECTO_1));
        when(repository.saveAndFlush(existente)).thenReturn(existente);
        SolicitudResponse r = service.actualizar(1L, Fixtures.request(1L, "EN_REVISION"));
        assertThat(r.idProyecto()).isEqualTo(1L);
        assertThat(r.estado()).isEqualTo(EstadoSolicitud.EN_REVISION);
    }

    @Test
    void actualizarConElMismoProyectoNoConsultaElCatalogo() {
        Solicitud existente = Fixtures.solicitud(1, EstadoSolicitud.PENDIENTE, 1L);
        when(repository.findById(1L)).thenReturn(Optional.of(existente));
        when(repository.saveAndFlush(existente)).thenReturn(existente);
        service.actualizar(1L, Fixtures.request(1L, null));
        verify(catalogoClient, never()).obtenerProyecto(anyLong());
    }

    @Test
    void actualizarRespondidaDa409() {
        when(repository.findById(5L)).thenReturn(Optional.of(Fixtures.solicitud(5, EstadoSolicitud.RESPONDIDA, null)));
        assertThatThrownBy(() -> service.actualizar(5L, Fixtures.request(null, null)))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("La solicitud 5 ya fue RESPONDIDA y no se puede editar");
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void actualizarInexistenteDa404() {
        when(repository.findById(8L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.actualizar(8L, Fixtures.request(null, null)))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void cambiarEstado() {
        Solicitud existente = Fixtures.solicitud(1, EstadoSolicitud.PENDIENTE, null);
        when(repository.findById(1L)).thenReturn(Optional.of(existente));
        when(repository.saveAndFlush(existente)).thenReturn(existente);
        assertThat(service.cambiarEstado(1L, "RESPONDIDA").estado()).isEqualTo(EstadoSolicitud.RESPONDIDA);
        ArgumentCaptor<Solicitud> captor = ArgumentCaptor.forClass(Solicitud.class);
        verify(repository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getEstado()).isEqualTo(EstadoSolicitud.RESPONDIDA);
    }

    @Test
    void cambiarAlMismoEstadoNoGuarda() {
        when(repository.findById(1L)).thenReturn(Optional.of(Fixtures.solicitud(1, EstadoSolicitud.RESPONDIDA, null)));
        assertThat(service.cambiarEstado(1L, "RESPONDIDA").estado()).isEqualTo(EstadoSolicitud.RESPONDIDA);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void reabrirUnaRespondidaDa409() {
        when(repository.findById(1L)).thenReturn(Optional.of(Fixtures.solicitud(1, EstadoSolicitud.RESPONDIDA, null)));
        assertThatThrownBy(() -> service.cambiarEstado(1L, "PENDIENTE")).isInstanceOf(ConflictoException.class);
    }

    @Test
    void eliminarExistenteEInexistente() {
        Solicitud s = Fixtures.solicitud(1, EstadoSolicitud.RESPONDIDA, null);
        when(repository.findById(1L)).thenReturn(Optional.of(s));
        when(repository.findById(2L)).thenReturn(Optional.empty());
        service.eliminar(1L);
        verify(repository).delete(s);
        assertThatThrownBy(() -> service.eliminar(2L)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    // ------------------------------------------------------------ idempotencia con idCliente (Fase 8)

    private static SolicitudRequest conCliente(String idCliente) {
        SolicitudRequest r = Fixtures.request(1L, null);
        return new SolicitudRequest(r.nombre(), r.organizacion(), r.email(), r.perfil(), r.mensaje(), r.idProyecto(),
                r.estado(), r.dispositivoId(), idCliente);
    }

    @Test
    void crearIdempotentePrimeraVezCreaYGuardaElIdClienteEnMinusculas() {
        when(repository.findByDispositivoIdAndIdCliente(Fixtures.DISPOSITIVO, "8d1f0c2a-4b7e-4f19-9a3c-2e6b5d7f8a90"))
                .thenReturn(Optional.empty());
        when(catalogoClient.obtenerProyecto(1L)).thenReturn(Optional.of(Fixtures.PROYECTO_1));
        guardarDevuelveConId();

        SolicitudService.Creacion c = service.crearIdempotente(conCliente("8D1F0C2A-4B7E-4F19-9A3C-2E6B5D7F8A90"));

        assertThat(c.nueva()).isTrue();
        assertThat(c.solicitud().idCliente()).isEqualTo("8d1f0c2a-4b7e-4f19-9a3c-2e6b5d7f8a90");
    }

    @Test
    void crearIdempotenteRepetidoDevuelveLaExistenteSinGuardarNiConsultarElCatalogo() {
        Solicitud existente = Fixtures.solicitud(7L, EstadoSolicitud.PENDIENTE, 1L);
        existente.setIdCliente("8d1f0c2a-4b7e-4f19-9a3c-2e6b5d7f8a90");
        when(repository.findByDispositivoIdAndIdCliente(Fixtures.DISPOSITIVO, "8d1f0c2a-4b7e-4f19-9a3c-2e6b5d7f8a90"))
                .thenReturn(Optional.of(existente));

        SolicitudService.Creacion c = service.crearIdempotente(conCliente("8d1f0c2a-4b7e-4f19-9a3c-2e6b5d7f8a90"));

        assertThat(c.nueva()).isFalse();
        assertThat(c.solicitud().idSolicitud()).isEqualTo(7L);
        verify(repository, never()).save(any(Solicitud.class));
        verify(catalogoClient, never()).obtenerProyecto(anyLong());
    }

    @Test
    void crearIdempotenteSinIdClienteSiempreCreaUnaNueva() {
        guardarDevuelveConId();
        SolicitudService.Creacion c = service.crearIdempotente(Fixtures.request(null, null));
        assertThat(c.nueva()).isTrue();
        assertThat(c.solicitud().idCliente()).isNull();
        verify(repository, never()).findByDispositivoIdAndIdCliente(any(), any());
        assertThat(service.buscarPorCliente(Fixtures.DISPOSITIVO, null)).isEmpty();
    }
}
