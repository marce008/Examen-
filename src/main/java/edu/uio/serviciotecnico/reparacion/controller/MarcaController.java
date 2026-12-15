package edu.uio.serviciotecnico.reparacion.controller;

import edu.uio.serviciotecnico.reparacion.dto.MarcaRequest;
import edu.uio.serviciotecnico.reparacion.dto.MarcaResponse;
import edu.uio.serviciotecnico.reparacion.service.MarcaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

/** Controller delgado de marcas de celulares (/api/v1/marcas). */
@RestController
@RequestMapping("/api/v1/marcas")
public class MarcaController {

    private final MarcaService marcaService;

    public MarcaController(MarcaService marcaService) {
        this.marcaService = marcaService;
    }

    @GetMapping
    public List<MarcaResponse> listar() {
        return marcaService.listar();
    }

    @GetMapping("/{id}")
    public MarcaResponse buscar(@PathVariable long id) {
        return marcaService.buscarPorId(id);
    }

    @PostMapping
    public ResponseEntity<MarcaResponse> crear(@Valid @RequestBody MarcaRequest datos) {
        MarcaResponse creada = marcaService.crear(datos);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creada.id()).toUri()).body(creada);
    }
}
