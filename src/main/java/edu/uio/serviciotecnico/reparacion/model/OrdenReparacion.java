package edu.uio.serviciotecnico.reparacion.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Fila de la tabla orden_reparacion, con el nombre y garantía de la marca ya unidos (JOIN). */
public record OrdenReparacion(
        Long id,
        String codigo,
        String clienteNombre,
        String imei,
        LocalDate fechaIngreso,
        BigDecimal costo,
        String estado,
        long marcaId,
        String marcaNombre,
        int marcaGarantiaDias,
        LocalDateTime creadoEn) {
}
