package edu.uio.serviciotecnico.reparacion.dto;

import java.util.List;

public record ResultadoCargaCsv(
        int recibidas,
        int correctas,
        int errores,
        double tiempoServidorMs,
        List<ResultadoFilaSoap> resultados) {
}
