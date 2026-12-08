package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos del cliente de una venta; no tiene que ser paciente. Opcionales, salvo en vacunas y estudios: ahí la CURP es
 * obligatoria y, si la persona no es paciente ni compró antes con esa CURP, también nombre, apellido paterno y
 * teléfono. El correo sirve para avisar que los resultados de un estudio están listos.
 */
public record ClienteRequest(
        @Size(max = 50) String nombre,
        @Size(max = 50) String apePat,
        @Size(max = 50) String apeMat,
        @Pattern(regexp = "\\+?\\d{7,14}", message = "debe ser un número telefónico válido") String telefono,
        @Pattern(regexp = "[A-Za-z0-9]{18}", message = "debe tener 18 caracteres alfanuméricos") String curp,
        @Email @Size(max = 100) String correo
) {
}
