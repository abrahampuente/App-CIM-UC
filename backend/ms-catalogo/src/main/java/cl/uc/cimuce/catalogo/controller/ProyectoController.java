package cl.uc.cimuce.catalogo.controller;

import cl.uc.cimuce.catalogo.dto.IntegranteResponse;
import cl.uc.cimuce.catalogo.dto.ProyectoRequest;
import cl.uc.cimuce.catalogo.dto.ProyectoResponse;
import cl.uc.cimuce.catalogo.service.ProyectoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/proyectos")
@Tag(name = "Proyectos", description = "Catálogo de proyectos, capacidades I+D y publicaciones")
public class ProyectoController {

    private final ProyectoService service;

    public ProyectoController(ProyectoService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Lista el catálogo con filtros combinables (sin distinguir mayúsculas ni tildes)")
    public List<ProyectoResponse> listar(
            @Parameter(description = "PROYECTO, CAPACIDAD_ID o PUBLICACION") @RequestParam(required = false) String tipo,
            @Parameter(description = "Área temática, p. ej. Sustentabilidad") @RequestParam(required = false) String area,
            @Parameter(description = "Texto libre en título, área y descripciones") @RequestParam(required = false) String q) {
        return service.listar(tipo, area, q);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtiene un ítem por id")
    public ProyectoResponse obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @GetMapping("/recomendados")
    @Operation(summary = "Ítems afines a un perfil (Matchmaking)")
    public List<ProyectoResponse> recomendados(
            @Parameter(description = "EMPRESA, ACADEMIA o SECTOR_PUBLICO") @RequestParam String perfil) {
        return service.recomendados(perfil);
    }

    @GetMapping("/qr/{codigoQr}")
    @Operation(summary = "Resuelve un código QR de la feria (CIMUC-P-001) a su proyecto")
    public ProyectoResponse porCodigoQr(@PathVariable String codigoQr) {
        return service.porCodigoQr(codigoQr);
    }

    @GetMapping("/{id}/integrantes")
    @Operation(summary = "Integrantes del equipo de un ítem")
    public List<IntegranteResponse> integrantes(@PathVariable Long id) {
        return service.integrantesDe(id);
    }

    @PostMapping
    @Operation(summary = "Crea un ítem (201 + header Location)")
    public ResponseEntity<ProyectoResponse> crear(@Valid @RequestBody ProyectoRequest request) {
        ProyectoResponse creado = service.crear(request);
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(creado.idProyecto())
                .toUri();
        return ResponseEntity.created(ubicacion).body(creado);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Reemplaza un ítem existente")
    public ProyectoResponse actualizar(@PathVariable Long id, @Valid @RequestBody ProyectoRequest request) {
        return service.actualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Elimina un ítem y sus relaciones con integrantes (204)")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
