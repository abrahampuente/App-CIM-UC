package cl.uc.cimuce.catalogo.controller;

import cl.uc.cimuce.catalogo.dto.NovedadResponse;
import cl.uc.cimuce.catalogo.service.NovedadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/novedades")
@Tag(name = "Novedades", description = "Noticias del centro")
public class NovedadController {

    private final NovedadService service;

    public NovedadController(NovedadService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Lista las novedades")
    public List<NovedadResponse> listar() {
        return service.listar();
    }
}
