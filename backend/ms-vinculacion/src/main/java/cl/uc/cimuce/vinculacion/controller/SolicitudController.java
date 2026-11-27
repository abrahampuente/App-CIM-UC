package cl.uc.cimuce.vinculacion.controller;

import cl.uc.cimuce.vinculacion.dto.EstadoRequest;
import cl.uc.cimuce.vinculacion.dto.SolicitudRequest;
import cl.uc.cimuce.vinculacion.dto.SolicitudResponse;
import cl.uc.cimuce.vinculacion.entity.Formatos;
import cl.uc.cimuce.vinculacion.service.SolicitudService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

@RestController
@RequestMapping("/api/v1/solicitudes")
@Tag(name = "Solicitudes", description = "Solicitudes de contacto enviadas desde la app")
public class SolicitudController {

    private final SolicitudService service;

    public SolicitudController(SolicitudService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Crea una solicitud (estado PENDIENTE por defecto). Valida idProyecto contra ms-catalogo. "
            + "Idempotente con idCliente: si ya existe la misma (dispositivoId, idCliente) responde 200 con la existente")
    @ApiResponse(responseCode = "201", description = "Solicitud creada")
    @ApiResponse(responseCode = "200", description = "Ya existía una solicitud con ese idCliente para el dispositivo (reintento)")
    public ResponseEntity<SolicitudResponse> crear(@Valid @RequestBody SolicitudRequest request) {
        SolicitudService.Creacion resultado;
        try {
            resultado = service.crearIdempotente(request);
        } catch (DataIntegrityViolationException e) {
            // Carrera: dos POST con el mismo idCliente llegaron a la vez y el segundo chocó con el índice único.
            resultado = service.buscarPorCliente(request.dispositivoId(), request.idCliente())
                    .map(existente -> new SolicitudService.Creacion(existente, false))
                    .orElseThrow(() -> e);
        }
        SolicitudResponse solicitud = resultado.solicitud();
        if (!resultado.nueva()) {
            return ResponseEntity.ok(solicitud);
        }
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(solicitud.idSolicitud()).toUri()).body(solicitud);
    }

    @GetMapping
    @Operation(summary = "Solicitudes de un dispositivo, de la más reciente a la más antigua")
    public List<SolicitudResponse> listar(
            @RequestParam @Pattern(regexp = Formatos.REGEX_UUID, message = Formatos.MENSAJE_UUID) String dispositivoId) {
        return service.listarPorDispositivo(dispositivoId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtiene una solicitud")
    public SolicitudResponse obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Reemplaza los datos de una solicitud (409 si ya está RESPONDIDA)")
    public SolicitudResponse actualizar(@PathVariable Long id, @Valid @RequestBody SolicitudRequest request) {
        return service.actualizar(id, request);
    }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Cambia solo el estado (409 si ya está RESPONDIDA)")
    public SolicitudResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody EstadoRequest request) {
        return service.cambiarEstado(id, request.estado());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Elimina una solicitud (204)")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
