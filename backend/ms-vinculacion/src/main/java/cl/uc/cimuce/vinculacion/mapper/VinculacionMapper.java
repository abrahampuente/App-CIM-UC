package cl.uc.cimuce.vinculacion.mapper;

import cl.uc.cimuce.vinculacion.dto.EscaneoResponse;
import cl.uc.cimuce.vinculacion.dto.FavoritoResponse;
import cl.uc.cimuce.vinculacion.dto.SolicitudRequest;
import cl.uc.cimuce.vinculacion.dto.SolicitudResponse;
import cl.uc.cimuce.vinculacion.entity.Escaneo;
import cl.uc.cimuce.vinculacion.entity.Favorito;
import cl.uc.cimuce.vinculacion.entity.PerfilUsuario;
import cl.uc.cimuce.vinculacion.entity.Solicitud;

/** Mapper manual entidad <-> DTO. */
public final class VinculacionMapper {

    private VinculacionMapper() {
    }

    /** Copia los datos editables (no toca estado, dispositivoId ni fechas). */
    public static void copiarDatos(SolicitudRequest r, Solicitud s) {
        s.setNombre(r.nombre().trim());
        s.setOrganizacion(r.organizacion().trim());
        s.setEmail(r.email().trim().toLowerCase());
        s.setPerfil(PerfilUsuario.valueOf(r.perfil()));
        s.setMensaje(r.mensaje().trim());
        s.setIdProyecto(r.idProyecto());
    }

    public static SolicitudResponse toResponse(Solicitud s) {
        return new SolicitudResponse(s.getIdSolicitud(), s.getNombre(), s.getOrganizacion(), s.getEmail(),
                s.getPerfil(), s.getMensaje(), s.getIdProyecto(), s.getEstado(), s.getDispositivoId(),
                s.getFechaCreacion(), s.getFechaActualizacion(), s.getIdCliente());
    }

    public static FavoritoResponse toResponse(Favorito f) {
        return new FavoritoResponse(f.getIdFavorito(), f.getDispositivoId(), f.getIdProyecto(), f.getFechaCreacion());
    }

    public static EscaneoResponse toResponse(Escaneo e, Boolean favoritoCreado) {
        return new EscaneoResponse(e.getIdEscaneo(), e.getDispositivoId(), e.getCodigoQr(), e.getIdProyecto(),
                e.getTituloProyecto(), e.getFechaEscaneo(), favoritoCreado);
    }
}
