package edu.uio.serviciotecnico.reparacion.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Datos de entrada para crear una marca de celular. */
public record MarcaRequest(
        @NotBlank(message = "El nombre de la marca es obligatorio.")
        @Size(min = 2, max = 80, message = "El nombre debe tener entre 2 y 80 caracteres.")
        String nombre,

        @NotNull(message = "Los días de garantía son obligatorios.")
        @Min(value = 0, message = "La garantía no puede ser negativa.")
        @Max(value = 365, message = "La garantía no puede superar los 365 días.")
        Integer garantiaDias) {
}
