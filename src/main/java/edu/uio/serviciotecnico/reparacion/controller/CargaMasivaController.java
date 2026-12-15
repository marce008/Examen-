package edu.uio.serviciotecnico.reparacion.controller;

import edu.uio.serviciotecnico.reparacion.dto.FilaMarcaCsv;
import edu.uio.serviciotecnico.reparacion.dto.FilaOrdenSoap;
import edu.uio.serviciotecnico.reparacion.dto.MarcaRequest;
import edu.uio.serviciotecnico.reparacion.dto.ResultadoCargaCsv;
import edu.uio.serviciotecnico.reparacion.dto.ResultadoCargaSoap;
import edu.uio.serviciotecnico.reparacion.dto.ResultadoFilaSoap;
import edu.uio.serviciotecnico.reparacion.service.MarcaService;
import edu.uio.serviciotecnico.reparacion.service.OrdenReparacionService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Carga masiva desde CSV (/api/v1/carga/ordenes y /api/v1/carga/marcas).
 * No permite datos duplicados ni en el lote ni respecto a la base de datos.
 */
@RestController
@RequestMapping("/api/v1/carga")
public class CargaMasivaController {

    private final OrdenReparacionService ordenService;
    private final MarcaService marcaService;

    public CargaMasivaController(OrdenReparacionService ordenService, MarcaService marcaService) {
        this.ordenService = ordenService;
        this.marcaService = marcaService;
    }

    @PostMapping("/ordenes")
    public ResultadoCargaCsv cargarOrdenes(@RequestBody List<FilaOrdenSoap> filas) {
        List<FilaOrdenSoap> entrada = filas == null ? List.of() : filas;
        ResultadoCargaSoap res = ordenService.cargarMasivo(entrada);
        int total = res.resultados().size();
        return new ResultadoCargaCsv(total, res.correctos(), total - res.correctos(), res.tiempoServidorMs(), res.resultados());
    }

    @PostMapping("/marcas")
    public ResultadoCargaCsv cargarMarcas(@RequestBody List<FilaMarcaCsv> filas) {
        long inicio = System.nanoTime();
        List<FilaMarcaCsv> entrada = filas == null ? List.of() : filas;
        List<ResultadoFilaSoap> resultados = new ArrayList<>(entrada.size());
        Set<String> nombresEnLote = new HashSet<>();
        int correctos = 0;

        for (FilaMarcaCsv f : entrada) {
            try {
                String nombre = f.nombre() == null ? "" : f.nombre().trim();
                if (nombre.length() < 2 || nombre.length() > 80) {
                    throw new IllegalArgumentException("El nombre debe tener entre 2 y 80 caracteres.");
                }
                if (!nombresEnLote.add(nombre.toLowerCase())) {
                    throw new IllegalStateException("Marca duplicada en el archivo CSV: " + nombre + ".");
                }
                if (f.garantiaDias() == null || f.garantiaDias() < 0 || f.garantiaDias() > 365) {
                    throw new IllegalArgumentException("La garantía debe estar entre 0 y 365 días.");
                }
                var creada = marcaService.crear(new MarcaRequest(nombre, f.garantiaDias()));
                correctos++;
                resultados.add(new ResultadoFilaSoap(f.fila(), true, creada.id(), "Registrada: " + creada.nombre()));
            } catch (Exception e) {
                resultados.add(new ResultadoFilaSoap(f.fila(), false, null, e.getMessage()));
            }
        }
        double ms = (System.nanoTime() - inicio) / 1_000_000.0;
        return new ResultadoCargaCsv(entrada.size(), correctos, entrada.size() - correctos, ms, resultados);
    }
}
