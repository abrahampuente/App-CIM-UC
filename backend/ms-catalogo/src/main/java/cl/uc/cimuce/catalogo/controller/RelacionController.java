package cl.uc.cimuce.catalogo.controller;

import cl.uc.cimuce.catalogo.dto.RelacionResponse;
import cl.uc.cimuce.catalogo.service.RelacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/proyectos-integrantes")
@Tag(name = "Relaciones", description = "Tabla relacional Proyecto - Integrante completa")
public class RelacionController {

    private final RelacionService service;

    public RelacionController(RelacionService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Todas las relaciones con su orden dentro de cada equipo (sincronización de la app en 1 request)")
    public List<RelacionResponse> listar() {
        return service.listar();
    }
}
