package cl.uc.cimuce.catalogo.config;

import cl.uc.cimuce.catalogo.entity.Catalogos;
import cl.uc.cimuce.catalogo.entity.Integrante;
import cl.uc.cimuce.catalogo.entity.Novedad;
import cl.uc.cimuce.catalogo.entity.PerfilUsuario;
import cl.uc.cimuce.catalogo.entity.Proyecto;
import cl.uc.cimuce.catalogo.entity.ProyectoIntegrante;
import cl.uc.cimuce.catalogo.entity.TipoContenido;
import cl.uc.cimuce.catalogo.repository.IntegranteRepository;
import cl.uc.cimuce.catalogo.repository.NovedadRepository;
import cl.uc.cimuce.catalogo.repository.ProyectoIntegranteRepository;
import cl.uc.cimuce.catalogo.repository.ProyectoRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Carga los datos sintéticos (26 ítems, 8 integrantes, relaciones y 4 novedades) cuando la base está vacía.
 * El JSON se generó desde el ProyectoRepository en memoria de la app para conservar exactamente los textos.
 */
@Component
@ConditionalOnProperty(name = "catalogo.seed.enabled", havingValue = "true", matchIfMissing = true)
public class SeedDataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedDataLoader.class);
    private static final String RUTA_SEED = "seed/catalogo-seed.json";

    private final ProyectoRepository proyectoRepository;
    private final IntegranteRepository integranteRepository;
    private final ProyectoIntegranteRepository relacionRepository;
    private final NovedadRepository novedadRepository;
    private final ObjectMapper objectMapper;

    public SeedDataLoader(ProyectoRepository proyectoRepository, IntegranteRepository integranteRepository,
                          ProyectoIntegranteRepository relacionRepository, NovedadRepository novedadRepository,
                          ObjectMapper objectMapper) {
        this.proyectoRepository = proyectoRepository;
        this.integranteRepository = integranteRepository;
        this.relacionRepository = relacionRepository;
        this.novedadRepository = novedadRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void run(String... args) throws IOException {
        if (proyectoRepository.count() > 0) {
            log.info("Seed omitido: la base de catálogo ya tiene datos");
            return;
        }
        Seed seed;
        try (InputStream in = new ClassPathResource(RUTA_SEED).getInputStream()) {
            seed = objectMapper.readValue(in, Seed.class);
        }

        Map<Long, Proyecto> proyectos = new HashMap<>();
        for (SeedProyecto s : seed.proyectos()) {
            Proyecto p = new Proyecto();
            p.setTitulo(s.titulo());
            p.setDescripcionBreve(s.descripcionBreve());
            p.setDescripcionDetallada(s.descripcionDetallada());
            p.setTipoContenido(s.tipoContenido());
            p.setAreaTematica(s.areaTematica());
            p.setAnoEjecucion(s.anoEjecucion());
            p.setEstadoProyecto(s.estadoProyecto());
            p.setImagenKey(s.imagenKey());
            if (s.tipoContenido() == TipoContenido.PROYECTO) {
                p.setCodigoQr(String.format(Catalogos.FORMATO_CODIGO_QR, s.idProyecto()));
            }
            p.getPerfilesAfines().addAll(s.perfilesAfines());
            Proyecto guardado = proyectoRepository.save(p);
            avisarSiCambiaId("proyecto", s.idProyecto(), guardado.getIdProyecto());
            proyectos.put(s.idProyecto(), guardado);
        }

        Map<Long, Integrante> integrantes = new HashMap<>();
        for (SeedIntegrante s : seed.integrantes()) {
            Integrante i = new Integrante();
            i.setNombreCompleto(s.nombreCompleto());
            i.setNombreCorto(s.nombreCorto());
            i.setRolCargo(s.rolCargo());
            i.setOrganizacionAsociada(s.organizacionAsociada());
            Integrante guardado = integranteRepository.save(i);
            avisarSiCambiaId("integrante", s.idIntegrante(), guardado.getIdIntegrante());
            integrantes.put(s.idIntegrante(), guardado);
        }

        for (SeedRelacion r : seed.relaciones()) {
            relacionRepository.save(new ProyectoIntegrante(proyectos.get(r.idProyecto()), integrantes.get(r.idIntegrante())));
        }

        for (SeedNovedad s : seed.novedades()) {
            Novedad n = new Novedad();
            n.setTitulo(s.titulo());
            n.setResumen(s.resumen());
            n.setFecha(s.fecha());
            n.setImagenKey(s.imagenKey());
            novedadRepository.save(n);
        }
        log.info("Seed cargado: {} ítems, {} integrantes, {} relaciones, {} novedades",
                seed.proyectos().size(), seed.integrantes().size(), seed.relaciones().size(), seed.novedades().size());
    }

    private static void avisarSiCambiaId(String entidad, Long esperado, Long real) {
        if (!esperado.equals(real)) {
            log.warn("El {} del seed con id {} quedó con id {}; la app usa los ids del seed", entidad, esperado, real);
        }
    }

    record Seed(List<SeedProyecto> proyectos, List<SeedIntegrante> integrantes,
                List<SeedRelacion> relaciones, List<SeedNovedad> novedades) {
    }

    record SeedProyecto(Long idProyecto, String titulo, String descripcionBreve, String descripcionDetallada,
                        TipoContenido tipoContenido, String areaTematica, Integer anoEjecucion, String estadoProyecto,
                        String imagenKey, List<PerfilUsuario> perfilesAfines) {
    }

    record SeedIntegrante(Long idIntegrante, String nombreCompleto, String nombreCorto, String rolCargo,
                          String organizacionAsociada) {
    }

    record SeedRelacion(Long idRelacion, Long idProyecto, Long idIntegrante) {
    }

    record SeedNovedad(Long idNovedad, String titulo, String resumen, String fecha, String imagenKey) {
    }
}
