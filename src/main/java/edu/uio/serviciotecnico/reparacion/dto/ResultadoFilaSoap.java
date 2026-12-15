package edu.uio.serviciotecnico.reparacion.dto;

public record ResultadoFilaSoap(
        int fila,
        boolean correcto,
        Long id,
        String mensaje) {
}
