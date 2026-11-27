package cl.uc.cimuce.catalogo.service;

import cl.uc.cimuce.catalogo.dto.IntegranteResponse;
import cl.uc.cimuce.catalogo.dto.ProyectoRequest;
import cl.uc.cimuce.catalogo.dto.ProyectoResponse;
import cl.uc.cimuce.catalogo.entity.Catalogos;
import cl.uc.cimuce.catalogo.entity.PerfilUsuario;
import cl.uc.cimuce.catalogo.entity.Proyecto;
import cl.uc.cimuce.catalogo.entity.TipoContenido;
import cl.uc.cimuce.catalogo.exception.ConflictoException;
import cl.uc.cimuce.catalogo.exception.RecursoNoEncontradoException;
import cl.uc.cimuce.catalogo.mapper.CatalogoMapper;
import cl.uc.cimuce.catalogo.repository.ProyectoIntegranteRepository;
import cl.uc.cimuce.catalogo.repository.ProyectoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

@Service
@Transactional(readOnly = true)
public class ProyectoService {

    private final ProyectoRepository proyectoRepository;
    private final ProyectoIntegranteRepository relacionRepository;

    public ProyectoService(ProyectoRepository proyectoRepository, ProyectoIntegranteRepository relacionRepository) {
        this.proyectoRepository = proyectoRepository;
        this.relacionRepository = relacionRepository;
    }

    /**
     * Filtros combinables: tipo (enum), área y texto libre. Los nulos o vacíos no filtran.
     * Área y texto se comparan sin distinguir mayúsculas ni tildes.
     */
    public List<ProyectoResponse> listar(String tipo, String area, String q) {
        TipoContenido tipoFiltro = vacio(tipo) ? null : TextoNormalizado.aEnum(TipoContenido.class, tipo, "tipo");
        String areaFiltro = TextoNormalizado.normalizar(area);
        String consulta = TextoNormalizado.normalizar(q);

        return proyectoRepository.findAllByOrderByIdProyectoAsc().stream()
                .filter(p -> tipoFiltro == null || p.getTipoContenido() == tipoFiltro)
                .filter(p -> areaFiltro.isEmpty() || TextoNormalizado.normalizar(p.getAreaTematica()).equals(areaFiltro))
                .filter(p -> consulta.isEmpty() || coincideTexto(p, consulta))
                .map(CatalogoMapper::toResponse)
                .toList();
    }

    public ProyectoResponse obtener(Long id) {
        return CatalogoMapper.toResponse(buscar(id));
    }

    public List<ProyectoResponse> recomendados(String perfil) {
        PerfilUsuario perfilUsuario = TextoNormalizado.aEnum(PerfilUsuario.class, perfil, "perfil");
        return proyectoRepository.findAllByOrderByIdProyectoAsc().stream()
                .filter(p -> p.getPerfilesAfines().contains(perfilUsuario))
                .map(CatalogoMapper::toResponse)
                .toList();
    }

    public ProyectoResponse porCodigoQr(String codigoQr) {
        String codigo = codigoQr == null ? "" : codigoQr.trim();
        return proyectoRepository.findByCodigoQrIgnoreCase(codigo)
                .map(CatalogoMapper::toResponse)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un proyecto asociado al código QR '" + codigo + "'"));
    }

    public List<IntegranteResponse> integrantesDe(Long idProyecto) {
        buscar(idProyecto);
        return relacionRepository.findIntegrantesDeProyecto(idProyecto).stream()
                .map(CatalogoMapper::toResponse)
                .toList();
    }

    @Transactional
    public ProyectoResponse crear(ProyectoRequest request) {
        validarCodigoQrLibre(request.codigoQr(), null);
        Proyecto proyecto = new Proyecto();
        CatalogoMapper.copiar(request, proyecto);
        Proyecto guardado = proyectoRepository.save(proyecto);
        asignarCodigoQrSiFalta(guardado);
        return CatalogoMapper.toResponse(guardado);
    }

    @Transactional
    public ProyectoResponse actualizar(Long id, ProyectoRequest request) {
        Proyecto proyecto = buscar(id);
        validarCodigoQrLibre(request.codigoQr(), id);
        String codigoAnterior = proyecto.getCodigoQr();
        CatalogoMapper.copiar(request, proyecto);
        if (proyecto.getCodigoQr() == null && proyecto.getTipoContenido() == TipoContenido.PROYECTO) {
            proyecto.setCodigoQr(codigoAnterior); // un PUT sin código conserva el QR ya impreso
        }
        asignarCodigoQrSiFalta(proyecto);
        return CatalogoMapper.toResponse(proyectoRepository.save(proyecto));
    }

    @Transactional
    public void eliminar(Long id) {
        Proyecto proyecto = buscar(id);
        relacionRepository.deleteByProyectoId(id);
        proyectoRepository.delete(proyecto);
    }

    private Proyecto buscar(Long id) {
        return proyectoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un proyecto con id " + id));
    }

    private void validarCodigoQrLibre(String codigoQr, Long idActual) {
        if (codigoQr == null) {
            return;
        }
        proyectoRepository.findByCodigoQrIgnoreCase(codigoQr)
                .filter(otro -> !otro.getIdProyecto().equals(idActual))
                .ifPresent(otro -> {
                    throw new ConflictoException("El código QR " + codigoQr.toUpperCase(Locale.ROOT)
                            + " ya está asignado al proyecto " + otro.getIdProyecto());
                });
    }

    /** Los ítems de tipo PROYECTO sin QR reciben CIMUC-P-{id}, si ese código está libre. */
    private void asignarCodigoQrSiFalta(Proyecto proyecto) {
        if (proyecto.getTipoContenido() != TipoContenido.PROYECTO || proyecto.getCodigoQr() != null) {
            return;
        }
        String codigo = String.format(Catalogos.FORMATO_CODIGO_QR, proyecto.getIdProyecto());
        if (proyectoRepository.findByCodigoQrIgnoreCase(codigo).isEmpty()) {
            proyecto.setCodigoQr(codigo);
        }
    }

    private static boolean coincideTexto(Proyecto p, String consulta) {
        return Stream.of(p.getTitulo(), p.getAreaTematica(), p.getDescripcionBreve(), p.getDescripcionDetallada())
                .anyMatch(campo -> TextoNormalizado.normalizar(campo).contains(consulta));
    }

    private static boolean vacio(String s) {
        return s == null || s.isBlank();
    }
}
