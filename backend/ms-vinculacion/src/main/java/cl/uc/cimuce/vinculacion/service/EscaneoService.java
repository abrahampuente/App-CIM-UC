package cl.uc.cimuce.vinculacion.service;

import cl.uc.cimuce.vinculacion.client.CatalogoClient;
import cl.uc.cimuce.vinculacion.client.ProyectoResumen;
import cl.uc.cimuce.vinculacion.dto.EscaneoRequest;
import cl.uc.cimuce.vinculacion.dto.EscaneoResponse;
import cl.uc.cimuce.vinculacion.entity.Escaneo;
import cl.uc.cimuce.vinculacion.entity.Favorito;
import cl.uc.cimuce.vinculacion.exception.RecursoNoEncontradoException;
import cl.uc.cimuce.vinculacion.mapper.VinculacionMapper;
import cl.uc.cimuce.vinculacion.repository.EscaneoRepository;
import cl.uc.cimuce.vinculacion.repository.FavoritoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class EscaneoService {

    private final EscaneoRepository escaneoRepository;
    private final FavoritoRepository favoritoRepository;
    private final CatalogoClient catalogoClient;

    public EscaneoService(EscaneoRepository escaneoRepository, FavoritoRepository favoritoRepository,
                          CatalogoClient catalogoClient) {
        this.escaneoRepository = escaneoRepository;
        this.favoritoRepository = favoritoRepository;
        this.catalogoClient = catalogoClient;
    }

    /**
     * Resuelve el QR en ms-catalogo, guarda el escaneo y agrega el proyecto a favoritos si aún no estaba
     * (idempotente: escanear dos veces el mismo QR no duplica el favorito).
     */
    @Transactional
    public EscaneoResponse registrar(EscaneoRequest request) {
        String dispositivo = Dispositivo.normalizar(request.dispositivoId());
        String codigo = request.codigoQr().trim().toUpperCase(Locale.ROOT);
        ProyectoResumen proyecto = catalogoClient.resolverQr(codigo)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "El código QR " + codigo + " no corresponde a ningún proyecto"));

        Escaneo escaneo = new Escaneo();
        escaneo.setDispositivoId(dispositivo);
        escaneo.setCodigoQr(codigo);
        escaneo.setIdProyecto(proyecto.idProyecto());
        escaneo.setTituloProyecto(proyecto.titulo());
        Escaneo guardado = escaneoRepository.save(escaneo);

        boolean favoritoCreado = false;
        if (!favoritoRepository.existsByDispositivoIdAndIdProyecto(dispositivo, proyecto.idProyecto())) {
            favoritoRepository.save(new Favorito(dispositivo, proyecto.idProyecto()));
            favoritoCreado = true;
        }
        return VinculacionMapper.toResponse(guardado, favoritoCreado);
    }

    public List<EscaneoResponse> listar(String dispositivoId) {
        return escaneoRepository.findByDispositivoIdOrderByFechaEscaneoDescIdEscaneoDesc(Dispositivo.normalizar(dispositivoId))
                .stream().map(e -> VinculacionMapper.toResponse(e, null)).toList();
    }

    public EscaneoResponse obtener(Long id) {
        return escaneoRepository.findById(id)
                .map(e -> VinculacionMapper.toResponse(e, null))
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un escaneo con id " + id));
    }
}
