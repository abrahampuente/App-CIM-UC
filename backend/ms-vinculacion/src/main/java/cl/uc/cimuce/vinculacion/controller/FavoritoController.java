package cl.uc.cimuce.vinculacion.controller;

import cl.uc.cimuce.vinculacion.dto.FavoritoRequest;
import cl.uc.cimuce.vinculacion.dto.FavoritoResponse;
import cl.uc.cimuce.vinculacion.entity.Formatos;
import cl.uc.cimuce.vinculacion.service.FavoritoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

@RestController
@RequestMapping("/api/v1/favoritos")
@Tag(name = "Favoritos", description = "Proyectos favoritos por dispositivo")
public class FavoritoController {

    private final FavoritoService service;

    public FavoritoController(FavoritoService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Favoritos de un dispositivo")
    public List<FavoritoResponse> listar(
            @RequestParam @Pattern(regexp = Formatos.REGEX_UUID, message = Formatos.MENSAJE_UUID) String dispositivoId) {
        return service.listar(dispositivoId);
    }

    @PostMapping
    @Operation(summary = "Agrega un favorito (404 si el proyecto no existe en el catálogo, 409 si ya existe)")
    public ResponseEntity<FavoritoResponse> agregar(@Valid @RequestBody FavoritoRequest request) {
        FavoritoResponse creado = service.agregar(request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{dispositivoId}/{idProyecto}")
                .buildAndExpand(creado.dispositivoId(), creado.idProyecto()).toUri()).body(creado);
    }

    @GetMapping("/{dispositivoId}/{idProyecto}")
    @Operation(summary = "Consulta si un proyecto es favorito del dispositivo (404 si no)")
    public FavoritoResponse obtener(
            @PathVariable @Pattern(regexp = Formatos.REGEX_UUID, message = Formatos.MENSAJE_UUID) String dispositivoId,
            @PathVariable Long idProyecto) {
        return service.obtener(dispositivoId, idProyecto);
    }

    @DeleteMapping("/{dispositivoId}/{idProyecto}")
    @Operation(summary = "Quita un favorito (204; 404 si no existía)")
    public ResponseEntity<Void> eliminar(
            @PathVariable @Pattern(regexp = Formatos.REGEX_UUID, message = Formatos.MENSAJE_UUID) String dispositivoId,
            @PathVariable Long idProyecto) {
        service.eliminar(dispositivoId, idProyecto);
        return ResponseEntity.noContent().build();
    }
}
