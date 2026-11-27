package cl.uc.cimuce.catalogo.dto;

import cl.uc.cimuce.catalogo.entity.PerfilUsuario;
import cl.uc.cimuce.catalogo.entity.TipoContenido;

import java.util.List;

public record ProyectoResponse(
        Long idProyecto,
        String titulo,
        String descripcionBreve,
        String descripcionDetallada,
        TipoContenido tipoContenido,
        String areaTematica,
        Integer anoEjecucion,
        String estadoProyecto,
        String imagenKey,
        String codigoQr,
        List<PerfilUsuario> perfilesAfines
) {
}
