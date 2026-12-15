package edu.uio.serviciotecnico.reparacion.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Datos de entrada para crear o editar una orden de reparación. */
public record OrdenReparacionRequest(
        @NotBlank(message = "El código es obligatorio.")
        @Pattern(regexp = "^REP-[0-9]{4}$", message = "El código debe tener formato REP-0001.")
        String codigo,

        @NotBlank(message = "El nombre del cliente es obligatorio.")
        @Size(min = 2, max = 120, message = "El nombre del cliente debe tener entre 2 y 120 caracteres.")
        String clienteNombre,

        @NotBlank(message = "El IMEI es obligatorio.")
        @Pattern(regexp = "^[0-9]{15}$", message = "El IMEI debe tener exactamente 15 dígitos.")
        String imei,

        @NotNull(message = "La fecha de ingreso es obligatoria.")
        LocalDate fechaIngreso,

        @NotNull(message = "El costo es obligatorio.")
        @DecimalMin(value = "0.00", message = "El costo no puede ser negativo.")
        @Digits(integer = 8, fraction = 2, message = "El costo admite como máximo 8 enteros y 2 decimales.")
        BigDecimal costo,

        @NotBlank(message = "El estado es obligatorio.")
        @Pattern(regexp = "^(RECIBIDA|REPARADA|ENTREGADA)$", message = "El estado debe ser RECIBIDA, REPARADA o ENTREGADA.")
        String estado,

        @NotNull(message = "La marca es obligatoria.")
        @Positive(message = "La marca seleccionada no es válida.")
        Long marcaId) {
}
