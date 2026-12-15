package edu.uio.serviciotecnico.reparacion.dto;

import edu.uio.serviciotecnico.reparacion.model.OrdenReparacion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Datos de salida de una orden de reparación (incluye el nombre de la marca). */
public record OrdenReparacionResponse(
        Long id,
        String codigo,
        String clienteNombre,
        String imei,
        LocalDate fechaIngreso,
        BigDecimal costo,
        String estado,
        Long marcaId,
        String marcaNombre,
        Integer marcaGarantiaDias,
        LocalDateTime creadoEn) {

    public static OrdenReparacionResponse de(OrdenReparacion o) {
        return new OrdenReparacionResponse(
                o.id(),
                o.codigo(),
                o.clienteNombre(),
                o.imei(),
                o.fechaIngreso(),
                o.costo(),
                o.estado(),
                o.marcaId(),
                o.marcaNombre(),
                o.marcaGarantiaDias(),
                o.creadoEn());
    }
}
