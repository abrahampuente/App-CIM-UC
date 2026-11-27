package cl.uc.cimuce.catalogo.service;

import cl.uc.cimuce.catalogo.dto.IntegranteResponse;
import cl.uc.cimuce.catalogo.dto.ProyectoResponse;
import cl.uc.cimuce.catalogo.entity.PerfilUsuario;
import cl.uc.cimuce.catalogo.entity.Proyecto;
import cl.uc.cimuce.catalogo.entity.TipoContenido;
import cl.uc.cimuce.catalogo.exception.ConflictoException;
import cl.uc.cimuce.catalogo.exception.ParametroInvalidoException;
import cl.uc.cimuce.catalogo.exception.RecursoNoEncontradoException;
import cl.uc.cimuce.catalogo.repository.ProyectoIntegranteRepository;
import cl.uc.cimuce.catalogo.repository.ProyectoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProyectoServiceTest {

    @Mock
    private ProyectoRepository proyectoRepository;
    @Mock
    private ProyectoIntegranteRepository relacionRepository;
    @InjectMocks
    private ProyectoService service;

    private List<Long> ids(List<ProyectoResponse> lista) {
        return lista.stream().map(ProyectoResponse::idProyecto).toList();
    }

    @Nested
    class Listar {

        @BeforeEach
        void catalogo() {
            when(proyectoRepository.findAllByOrderByIdProyectoAsc()).thenReturn(Fixtures.catalogo());
        }

        @Test
        void sinFiltrosDevuelveTodo() {
            assertThat(ids(service.listar(null, null, null))).containsExactly(1L, 2L, 13L, 24L);
            assertThat(ids(service.listar("", " ", ""))).hasSize(4);
        }

        @Test
        void filtraPorTipoSinDistinguirMayusculas() {
            assertThat(ids(service.listar("proyecto", null, null))).containsExactly(1L, 2L);
            assertThat(ids(service.listar("Capacidad_ID", null, null))).containsExactly(13L);
        }

        @Test
        void filtraPorAreaSinTildes() {
            assertThat(ids(service.listar(null, "ingenieria estructural", null))).containsExactly(1L, 13L);
        }

        @Test
        void filtraPorTextoSinTildesNiMayusculas() {
            assertThat(ids(service.listar(null, null, "SISMICAS"))).containsExactly(1L);
            assertThat(ids(service.listar(null, null, "carbono"))).containsExactly(2L, 24L);
            assertThat(ids(service.listar(null, null, "detalle de capacidad"))).containsExactly(13L);
        }

        @Test
        void combinaTipoAreaYTexto() {
            assertThat(ids(service.listar("PUBLICACION", "Sustentabilidad", "parque"))).containsExactly(24L);
            assertThat(service.listar("PROYECTO", "Normalización", null)).isEmpty();
        }
    }

    @Test
    void listarConTipoInvalidoLanzaParametroInvalido() {
        assertThatThrownBy(() -> service.listar("NOTICIA", null, null))
                .isInstanceOf(ParametroInvalidoException.class)
                .hasMessageContaining("PROYECTO, CAPACIDAD_ID, PUBLICACION")
                .extracting("parametro").isEqualTo("tipo");
    }

    @Test
    void obtenerExistente() {
        when(proyectoRepository.findById(1L)).thenReturn(Optional.of(Fixtures.catalogo().get(0)));
        ProyectoResponse r = service.obtener(1L);
        assertThat(r.titulo()).startsWith("Sistema de Uniones");
        assertThat(r.codigoQr()).isEqualTo("CIMUC-P-001");
        assertThat(r.perfilesAfines()).containsExactly(PerfilUsuario.EMPRESA, PerfilUsuario.ACADEMIA);
    }

    @Test
    void obtenerInexistenteLanza404() {
        when(proyectoRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.obtener(99L))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe un proyecto con id 99");
    }

    @Test
    void recomendadosPorPerfil() {
        when(proyectoRepository.findAllByOrderByIdProyectoAsc()).thenReturn(Fixtures.catalogo());
        assertThat(ids(service.recomendados("SECTOR_PUBLICO"))).containsExactly(2L, 24L);
        assertThat(ids(service.recomendados("sector publico"))).containsExactly(2L, 24L);
        assertThat(ids(service.recomendados("empresa"))).containsExactly(1L, 13L);
    }

    @Test
    void recomendadosConPerfilInvalido() {
        assertThatThrownBy(() -> service.recomendados("ESTUDIANTE"))
                .isInstanceOf(ParametroInvalidoException.class)
                .extracting("parametro").isEqualTo("perfil");
    }

    @Test
    void porCodigoQrIgnoraMayusculasYEspacios() {
        Proyecto p = Fixtures.catalogo().get(0);
        when(proyectoRepository.findByCodigoQrIgnoreCase("cimuc-p-001")).thenReturn(Optional.of(p));
        assertThat(service.porCodigoQr(" cimuc-p-001 ").idProyecto()).isEqualTo(1L);
    }

    @Test
    void porCodigoQrInexistente() {
        when(proyectoRepository.findByCodigoQrIgnoreCase(anyString())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.porCodigoQr("CIMUC-P-999"))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessageContaining("CIMUC-P-999");
        assertThatThrownBy(() -> service.porCodigoQr(null)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void integrantesDeProyecto() {
        when(proyectoRepository.findById(1L)).thenReturn(Optional.of(Fixtures.catalogo().get(0)));
        when(relacionRepository.findIntegrantesDeProyecto(1L)).thenReturn(List.of(
                Fixtures.integrante(1, "Dra. Valentina Rocamora", "Dra. Valentina"),
                Fixtures.integrante(2, "Dr. Andrés Iturriaga", "Dr. Andrés")));
        List<IntegranteResponse> r = service.integrantesDe(1L);
        assertThat(r).extracting(IntegranteResponse::nombreCorto).containsExactly("Dra. Valentina", "Dr. Andrés");
    }

    @Test
    void integrantesDeProyectoInexistente() {
        when(proyectoRepository.findById(50L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.integrantesDe(50L)).isInstanceOf(RecursoNoEncontradoException.class);
        verify(relacionRepository, never()).findIntegrantesDeProyecto(anyLong());
    }

    @Nested
    class Crear {

        @BeforeEach
        void guardarAsignaId() {
            when(proyectoRepository.save(any(Proyecto.class))).thenAnswer(inv -> {
                Proyecto p = inv.getArgument(0);
                if (p.getIdProyecto() == null) {
                    p.setIdProyecto(27L);
                }
                return p;
            });
        }

        @Test
        void conCodigoQrLibreLoNormalizaAMayusculas() {
            when(proyectoRepository.findByCodigoQrIgnoreCase("cimuc-p-050")).thenReturn(Optional.empty());
            ProyectoResponse r = service.crear(Fixtures.request("PROYECTO", "cimuc-p-050"));
            assertThat(r.idProyecto()).isEqualTo(27L);
            assertThat(r.codigoQr()).isEqualTo("CIMUC-P-050");
            assertThat(r.tipoContenido()).isEqualTo(TipoContenido.PROYECTO);
            assertThat(r.perfilesAfines()).containsExactly(PerfilUsuario.EMPRESA, PerfilUsuario.ACADEMIA);
        }

        @Test
        void proyectoSinCodigoRecibeUnoGenerado() {
            when(proyectoRepository.findByCodigoQrIgnoreCase("CIMUC-P-027")).thenReturn(Optional.empty());
            assertThat(service.crear(Fixtures.request("PROYECTO", null)).codigoQr()).isEqualTo("CIMUC-P-027");
        }

        @Test
        void codigoGeneradoOcupadoQuedaSinQr() {
            when(proyectoRepository.findByCodigoQrIgnoreCase("CIMUC-P-027"))
                    .thenReturn(Optional.of(Fixtures.catalogo().get(0)));
            assertThat(service.crear(Fixtures.request("PROYECTO", null)).codigoQr()).isNull();
        }

        @Test
        void capacidadSinCodigoNoRecibeQr() {
            assertThat(service.crear(Fixtures.request("CAPACIDAD_ID", null)).codigoQr()).isNull();
        }
    }

    @Test
    void crearConCodigoQrDuplicadoLanzaConflicto() {
        when(proyectoRepository.findByCodigoQrIgnoreCase("CIMUC-P-001"))
                .thenReturn(Optional.of(Fixtures.catalogo().get(0)));
        assertThatThrownBy(() -> service.crear(Fixtures.request("PROYECTO", "CIMUC-P-001")))
                .isInstanceOf(ConflictoException.class)
                .hasMessageContaining("ya está asignado al proyecto 1");
        verify(proyectoRepository, never()).save(any());
    }

    @Test
    void actualizarConservaQrAnteriorSiNoSeEnvia() {
        Proyecto existente = Fixtures.catalogo().get(1);
        when(proyectoRepository.findById(2L)).thenReturn(Optional.of(existente));
        when(proyectoRepository.save(existente)).thenReturn(existente);
        ProyectoResponse r = service.actualizar(2L, Fixtures.request("PROYECTO", null));
        assertThat(r.titulo()).isEqualTo("Nuevo Proyecto de Prueba en Madera");
        assertThat(r.codigoQr()).isEqualTo("CIMUC-P-002");
        assertThat(r.anoEjecucion()).isEqualTo(2026);
    }

    @Test
    void actualizarConSuMismoCodigoNoEsConflicto() {
        Proyecto existente = Fixtures.catalogo().get(0);
        when(proyectoRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(proyectoRepository.findByCodigoQrIgnoreCase("CIMUC-P-001")).thenReturn(Optional.of(existente));
        when(proyectoRepository.save(existente)).thenReturn(existente);
        assertThat(service.actualizar(1L, Fixtures.request("PROYECTO", "CIMUC-P-001")).codigoQr())
                .isEqualTo("CIMUC-P-001");
    }

    @Test
    void actualizarConCodigoDeOtroLanzaConflicto() {
        when(proyectoRepository.findById(2L)).thenReturn(Optional.of(Fixtures.catalogo().get(1)));
        when(proyectoRepository.findByCodigoQrIgnoreCase("CIMUC-P-001"))
                .thenReturn(Optional.of(Fixtures.catalogo().get(0)));
        assertThatThrownBy(() -> service.actualizar(2L, Fixtures.request("PROYECTO", "CIMUC-P-001")))
                .isInstanceOf(ConflictoException.class);
    }

    @Test
    void actualizarInexistente() {
        when(proyectoRepository.findById(77L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.actualizar(77L, Fixtures.request("PROYECTO", null)))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void eliminarBorraRelacionesYProyecto() {
        Proyecto p = Fixtures.catalogo().get(0);
        when(proyectoRepository.findById(1L)).thenReturn(Optional.of(p));
        service.eliminar(1L);
        verify(relacionRepository).deleteByProyectoId(1L);
        verify(proyectoRepository).delete(p);
    }

    @Test
    void eliminarInexistente() {
        when(proyectoRepository.findById(5L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.eliminar(5L)).isInstanceOf(RecursoNoEncontradoException.class);
        verify(proyectoRepository, never()).delete(any());
    }
}
