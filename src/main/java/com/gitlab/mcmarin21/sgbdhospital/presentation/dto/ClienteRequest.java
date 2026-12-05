package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Datos opcionales del cliente de una venta; no tiene que ser paciente. */
public record ClienteRequest(
        @Size(max = 50) String nombre,
        @Size(max = 50) String apePat,
        @Size(max = 50) String apeMat,
        @Pattern(regexp = "\\+?\\d{7,14}", message = "debe ser un número telefónico válido") String telefono,
        @Pattern(regexp = "[A-Za-z0-9]{18}", message = "debe tener 18 caracteres alfanuméricos") String curp
) {
}
