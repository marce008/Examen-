package edu.uio.serviciotecnico.reparacion.dto;

import edu.uio.serviciotecnico.reparacion.model.Marca;

import java.time.LocalDateTime;

/** Datos de salida de una marca de celular. */
public record MarcaResponse(
        Long id,
        String nombre,
        Integer garantiaDias,
        LocalDateTime creadoEn) {

    public static MarcaResponse de(Marca m) {
        return new MarcaResponse(m.id(), m.nombre(), m.garantiaDias(), m.creadoEn());
    }
}
