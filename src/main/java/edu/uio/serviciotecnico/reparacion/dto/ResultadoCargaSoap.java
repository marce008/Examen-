package edu.uio.serviciotecnico.reparacion.dto;

import java.util.List;

public record ResultadoCargaSoap(
        List<ResultadoFilaSoap> resultados,
        int correctos,
        double tiempoServidorMs) {
}
