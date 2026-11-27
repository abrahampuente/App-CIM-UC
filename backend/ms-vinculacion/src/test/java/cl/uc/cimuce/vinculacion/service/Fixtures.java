package cl.uc.cimuce.vinculacion.service;

import cl.uc.cimuce.vinculacion.client.ProyectoResumen;
import cl.uc.cimuce.vinculacion.dto.SolicitudRequest;
import cl.uc.cimuce.vinculacion.entity.EstadoSolicitud;
import cl.uc.cimuce.vinculacion.entity.PerfilUsuario;
import cl.uc.cimuce.vinculacion.entity.Solicitud;

import java.time.Instant;

/** Datos sintéticos de prueba. */
public final class Fixtures {

    public static final String DISPOSITIVO = "3f2b8c1e-9a4d-4e7b-8c21-5d6f7a8b9c0d";
    public static final String DISPOSITIVO_MAYUS = "3F2B8C1E-9A4D-4E7B-8C21-5D6F7A8B9C0D";
    public static final ProyectoResumen PROYECTO_1 =
            new ProyectoResumen(1L, "Sistema de Uniones Mecánicas para CLT en Zonas Sísmicas", "CIMUC-P-001");

    private Fixtures() {
    }

    public static SolicitudRequest request(Long idProyecto, String estado) {
        return new SolicitudRequest("Camila Fuentes", "Constructora Ñuble Sur", "Camila.Fuentes@Ejemplo.cl",
                "EMPRESA", "Nos interesa conocer los ensayos de uniones mecánicas para CLT.", idProyecto, estado,
                DISPOSITIVO_MAYUS, null);
    }

    public static Solicitud solicitud(long id, EstadoSolicitud estado, Long idProyecto) {
        Solicitud s = new Solicitud();
        s.setIdSolicitud(id);
        s.setNombre("José Pérez");
        s.setOrganizacion("Municipalidad de Concepción");
        s.setEmail("jose.perez@ejemplo.cl");
        s.setPerfil(PerfilUsuario.SECTOR_PUBLICO);
        s.setMensaje("Consulta sobre viviendas industrializadas en madera.");
        s.setIdProyecto(idProyecto);
        s.setEstado(estado);
        s.setDispositivoId(DISPOSITIVO);
        s.setFechaCreacion(Instant.parse("2026-11-20T12:00:00Z"));
        s.setFechaActualizacion(Instant.parse("2026-11-20T12:00:00Z"));
        return s;
    }
}
