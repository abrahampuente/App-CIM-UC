package cl.uc.cimuce.catalogo.controller;

import cl.uc.cimuce.catalogo.dto.IntegranteResponse;
import cl.uc.cimuce.catalogo.dto.ProyectoResponse;
import cl.uc.cimuce.catalogo.service.IntegranteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/integrantes")
@Tag(name = "Integrantes", description = "Equipo del centro (datos sintéticos)")
public class IntegranteController {

    private final IntegranteService service;

    public IntegranteController(IntegranteService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Lista los integrantes")
    public List<IntegranteResponse> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtiene un integrante por id")
    public IntegranteResponse obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @GetMapping("/{id}/proyectos")
    @Operation(summary = "Ítems en los que participa un integrante")
    public List<ProyectoResponse> proyectos(@PathVariable Long id) {
        return service.proyectosDe(id);
    }
}
