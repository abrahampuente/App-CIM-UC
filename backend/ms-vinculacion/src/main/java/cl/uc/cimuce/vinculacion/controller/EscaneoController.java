package cl.uc.cimuce.vinculacion.controller;

import cl.uc.cimuce.vinculacion.dto.EscaneoRequest;
import cl.uc.cimuce.vinculacion.dto.EscaneoResponse;
import cl.uc.cimuce.vinculacion.entity.Formatos;
import cl.uc.cimuce.vinculacion.service.EscaneoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/api/v1/escaneos")
@Tag(name = "Escaneos", description = "Registro de QR escaneados en el Modo Feria")
public class EscaneoController {

    private final EscaneoService service;

    public EscaneoController(EscaneoService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Registra un escaneo: resuelve el QR en ms-catalogo y agrega el proyecto a favoritos si faltaba")
    public ResponseEntity<EscaneoResponse> registrar(@Valid @RequestBody EscaneoRequest request) {
        EscaneoResponse creado = service.registrar(request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creado.idEscaneo()).toUri()).body(creado);
    }

    @GetMapping
    @Operation(summary = "Historial de escaneos de un dispositivo")
    public List<EscaneoResponse> listar(
            @RequestParam @Pattern(regexp = Formatos.REGEX_UUID, message = Formatos.MENSAJE_UUID) String dispositivoId) {
        return service.listar(dispositivoId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtiene un escaneo")
    public EscaneoResponse obtener(@PathVariable Long id) {
        return service.obtener(id);
    }
}
