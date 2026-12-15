package edu.uio.serviciotecnico.reparacion.model;

import java.time.LocalDateTime;

/** Fila de la tabla marca. */
public record Marca(
        Long id,
        String nombre,
        int garantiaDias,
        LocalDateTime creadoEn) {
}
