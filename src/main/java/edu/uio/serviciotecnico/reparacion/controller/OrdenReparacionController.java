package edu.uio.serviciotecnico.reparacion.controller;

import edu.uio.serviciotecnico.seguridad.UsuarioAutenticado;
import edu.uio.serviciotecnico.reparacion.dto.OrdenReparacionRequest;
import edu.uio.serviciotecnico.reparacion.dto.OrdenReparacionResponse;
import edu.uio.serviciotecnico.reparacion.service.OrdenReparacionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

/**
 * Controller delgado de órdenes de reparación (/api/v1/ordenes-reparacion).
 * Todas las rutas exigen JWT (401 si falta). DELETE exige rol ADMIN (403 para otros roles).
 */
@RestController
@RequestMapping("/api/v1/ordenes-reparacion")
public class OrdenReparacionController {

    private final OrdenReparacionService ordenService;

    public OrdenReparacionController(OrdenReparacionService ordenService) {
        this.ordenService = ordenService;
    }

    @GetMapping
    public List<OrdenReparacionResponse> listar(@RequestParam(required = false) String q,
                                                @RequestParam(required = false) String estado) {
        return ordenService.listar(q, estado);
    }

    @GetMapping("/{id}")
    public OrdenReparacionResponse buscar(@PathVariable long id) {
        return ordenService.buscarPorId(id);
    }

    @PostMapping
    public ResponseEntity<OrdenReparacionResponse> crear(@Valid @RequestBody OrdenReparacionRequest datos) {
        OrdenReparacionResponse creada = ordenService.crear(datos);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creada.id()).toUri()).body(creada);
    }

    @PutMapping("/{id}")
    public OrdenReparacionResponse actualizar(@PathVariable long id,
                                              @Valid @RequestBody OrdenReparacionRequest datos) {
        return ordenService.actualizar(id, datos);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable long id,
                                         @RequestAttribute(UsuarioAutenticado.ATRIBUTO) UsuarioAutenticado quien) {
        ordenService.eliminar(id, quien);
        return ResponseEntity.noContent().build();
    }
}
