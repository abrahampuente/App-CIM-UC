package cl.uc.cimuce.catalogo.mapper;

import cl.uc.cimuce.catalogo.dto.IntegranteResponse;
import cl.uc.cimuce.catalogo.dto.NovedadResponse;
import cl.uc.cimuce.catalogo.dto.ProyectoRequest;
import cl.uc.cimuce.catalogo.dto.ProyectoResponse;
import cl.uc.cimuce.catalogo.entity.Integrante;
import cl.uc.cimuce.catalogo.entity.Novedad;
import cl.uc.cimuce.catalogo.entity.PerfilUsuario;
import cl.uc.cimuce.catalogo.entity.Proyecto;
import cl.uc.cimuce.catalogo.entity.TipoContenido;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Mapper manual entidad <-> DTO (sin MapStruct, para mantenerlo explícito). */
public final class CatalogoMapper {

    private CatalogoMapper() {
    }

    public static ProyectoResponse toResponse(Proyecto p) {
        return new ProyectoResponse(
                p.getIdProyecto(),
                p.getTitulo(),
                p.getDescripcionBreve(),
                p.getDescripcionDetallada(),
                p.getTipoContenido(),
                p.getAreaTematica(),
                p.getAnoEjecucion(),
                p.getEstadoProyecto(),
                p.getImagenKey(),
                p.getCodigoQr(),
                List.copyOf(p.getPerfilesAfines()));
    }

    /** Copia los datos del request sobre la entidad (crear o reemplazo completo). */
    public static void copiar(ProyectoRequest r, Proyecto p) {
        p.setTitulo(r.titulo().trim());
        p.setDescripcionBreve(r.descripcionBreve().trim());
        p.setDescripcionDetallada(r.descripcionDetallada().trim());
        p.setTipoContenido(TipoContenido.valueOf(r.tipoContenido()));
        p.setAreaTematica(r.areaTematica());
        p.setAnoEjecucion(r.anoEjecucion());
        p.setEstadoProyecto(r.estadoProyecto());
        p.setImagenKey(r.imagenKey());
        p.setCodigoQr(r.codigoQr() == null ? null : r.codigoQr().toUpperCase(Locale.ROOT));
        List<PerfilUsuario> perfiles = new ArrayList<>();
        for (String perfil : r.perfilesAfines()) {
            PerfilUsuario valor = PerfilUsuario.valueOf(perfil);
            if (!perfiles.contains(valor)) {
                perfiles.add(valor);
            }
        }
        p.getPerfilesAfines().clear();
        p.getPerfilesAfines().addAll(perfiles);
    }

    public static IntegranteResponse toResponse(Integrante i) {
        return new IntegranteResponse(
                i.getIdIntegrante(),
                i.getNombreCompleto(),
                i.getNombreCorto(),
                i.getRolCargo(),
                i.getOrganizacionAsociada());
    }

    public static NovedadResponse toResponse(Novedad n) {
        return new NovedadResponse(n.getIdNovedad(), n.getTitulo(), n.getResumen(), n.getFecha(), n.getImagenKey());
    }
}
