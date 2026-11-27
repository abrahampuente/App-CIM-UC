package cl.uc.cimuce.catalogo.service;

import cl.uc.cimuce.catalogo.dto.ProyectoRequest;
import cl.uc.cimuce.catalogo.entity.Integrante;
import cl.uc.cimuce.catalogo.entity.Novedad;
import cl.uc.cimuce.catalogo.entity.PerfilUsuario;
import cl.uc.cimuce.catalogo.entity.Proyecto;
import cl.uc.cimuce.catalogo.entity.TipoContenido;

import java.util.List;

/** Datos de prueba reutilizables (copiados del seed). */
public final class Fixtures {

    private Fixtures() {
    }

    public static Proyecto proyecto(long id, TipoContenido tipo, String titulo, String area, String qr,
                                    PerfilUsuario... perfiles) {
        Proyecto p = new Proyecto();
        p.setIdProyecto(id);
        p.setTitulo(titulo);
        p.setDescripcionBreve("Breve de " + titulo);
        p.setDescripcionDetallada("Detalle de " + titulo);
        p.setTipoContenido(tipo);
        p.setAreaTematica(area);
        p.setAnoEjecucion(2024);
        p.setEstadoProyecto("En curso");
        p.setImagenKey("img_madera_1");
        p.setCodigoQr(qr);
        p.getPerfilesAfines().addAll(List.of(perfiles));
        return p;
    }

    public static List<Proyecto> catalogo() {
        return List.of(
                proyecto(1, TipoContenido.PROYECTO, "Sistema de Uniones Mecánicas para CLT en Zonas Sísmicas",
                        "Ingeniería Estructural", "CIMUC-P-001", PerfilUsuario.EMPRESA, PerfilUsuario.ACADEMIA),
                proyecto(2, TipoContenido.PROYECTO, "Ciclo de Vida de Edificios en Madera: Huella de Carbono",
                        "Sustentabilidad", "CIMUC-P-002", PerfilUsuario.SECTOR_PUBLICO, PerfilUsuario.ACADEMIA),
                proyecto(13, TipoContenido.CAPACIDAD_ID, "Capacidad Sísmica de Marcos de Madera Laminada",
                        "Ingeniería Estructural", null, PerfilUsuario.ACADEMIA, PerfilUsuario.EMPRESA),
                proyecto(24, TipoContenido.PUBLICACION, "Carbono Almacenado en el Parque Habitacional de Madera",
                        "Sustentabilidad", null, PerfilUsuario.SECTOR_PUBLICO));
    }

    public static Integrante integrante(long id, String nombre, String corto) {
        Integrante i = new Integrante();
        i.setIdIntegrante(id);
        i.setNombreCompleto(nombre);
        i.setNombreCorto(corto);
        i.setRolCargo("Investigadora Principal");
        i.setOrganizacionAsociada("Centro UC de Innovación en Madera");
        return i;
    }

    public static Novedad novedad(long id, String titulo) {
        Novedad n = new Novedad();
        n.setIdNovedad(id);
        n.setTitulo(titulo);
        n.setResumen("Resumen " + id);
        n.setFecha("Junio 2026");
        n.setImagenKey("img_madera_4");
        return n;
    }

    public static ProyectoRequest request(String tipo, String codigoQr) {
        return new ProyectoRequest(
                "Nuevo Proyecto de Prueba en Madera",
                "Descripción breve de prueba.",
                "Descripción detallada de prueba con suficiente contenido.",
                tipo,
                "Sustentabilidad",
                2026,
                "En curso",
                "img_madera_2",
                codigoQr,
                List.of("EMPRESA", "ACADEMIA", "EMPRESA"));
    }
}
