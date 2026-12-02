package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Reglas de negocio 1.2.1: los pacientes inician sesión con CURP y contraseña.
 */
public record LoginPacienteRequest(
        @NotBlank String curp,
        @NotBlank String contrasena
) {
}
