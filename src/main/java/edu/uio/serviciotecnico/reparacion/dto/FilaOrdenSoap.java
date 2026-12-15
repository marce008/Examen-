package edu.uio.serviciotecnico.reparacion.dto;

import java.math.BigDecimal;

public record FilaOrdenSoap(
        int fila,
        String codigo,
        String clienteNombre,
        String imei,
        String fechaIngreso,
        BigDecimal costo,
        String estado,
        String marcaNombre) {
}
